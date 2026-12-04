from __future__ import annotations

import asyncio
import os
import re
import tempfile
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any
from urllib.parse import urlparse

import httpx
import requests
import yt_dlp

ALLOWED_IMAGE_HOSTS = (
    "lh3.googleusercontent.com",
    "lh4.googleusercontent.com",
    "lh5.googleusercontent.com",
    "lh6.googleusercontent.com",
    "yt3.googleusercontent.com",
    "yt3.ggpht.com",
    "i.ytimg.com",
    "i9.ytimg.com",
    "img.youtube.com",
)


@dataclass
class ResolvedStream:
    url: str
    mime_type: str
    http_headers: dict[str, str]
    content_length: int | None
    duration: float | None
    title: str | None
    expires_at: float


class StreamCache:
    """In-memory TTL cache for yt-dlp resolved audio stream URLs."""

    def __init__(self, ttl_seconds: int = 1500, max_entries: int = 200) -> None:
        self._ttl = ttl_seconds
        self._max = max_entries
        self._store: dict[str, ResolvedStream] = {}

    def get(self, video_id: str) -> ResolvedStream | None:
        entry = self._store.get(video_id)
        if not entry:
            return None
        if time.time() >= entry.expires_at:
            self._store.pop(video_id, None)
            return None
        return entry

    def set(self, video_id: str, entry: ResolvedStream) -> None:
        if len(self._store) >= self._max:
            oldest_key = min(self._store, key=lambda k: self._store[k].expires_at)
            self._store.pop(oldest_key, None)
        self._store[video_id] = entry

    def invalidate(self, video_id: str) -> None:
        self._store.pop(video_id, None)


_cache = StreamCache()


_INNERTUBE_CLIENTS = (
    {
        "headers": {
            "User-Agent": "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            "X-YouTube-Client-Name": "5",
            "X-YouTube-Client-Version": "20.10.4",
        },
        "client": {
            "clientName": "IOS",
            "clientVersion": "20.10.4",
            "deviceMake": "Apple",
            "deviceModel": "iPhone16,2",
            "osName": "iPhone",
            "osVersion": "18.3.2.22D82",
            "hl": "en",
            "gl": "US",
        },
    },
    {
        "headers": {
            "User-Agent": "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            "X-YouTube-Client-Name": "28",
            "X-YouTube-Client-Version": "1.65.10",
        },
        "client": {
            "clientName": "ANDROID_VR",
            "clientVersion": "1.65.10",
            "deviceMake": "Oculus",
            "deviceModel": "Quest 3",
            "androidSdkVersion": 32,
            "osName": "Android",
            "osVersion": "12L",
            "hl": "en",
            "gl": "US",
        },
    },
)


def _get_cookiefile() -> str | None:
    path_env = os.environ.get("YTMUSIC_COOKIES_FILE")
    if path_env and Path(path_env).is_file():
        return path_env
    cookies_txt = os.environ.get("YOUTUBE_COOKIES_TXT")
    if cookies_txt:
        target = Path(tempfile.gettempdir()) / "glassmusic_yt_cookies.txt"
        target.write_text(cookies_txt, encoding="utf-8")
        return str(target)
    return None


def _mime_from_ext_or_type(ext: str | None, raw_mime: str | None = None) -> str:
    if raw_mime:
        base = raw_mime.split(";")[0].strip().lower()
        if base.startswith("audio/"):
            return base
    mime_map = {
        "m4a": "audio/mp4",
        "mp4": "audio/mp4",
        "webm": "audio/webm",
        "opus": "audio/ogg",
        "mp3": "audio/mpeg",
    }
    return mime_map.get((ext or "m4a").lower(), "audio/mp4")


def _extract_via_ytdlp(video_id: str) -> ResolvedStream:
    url = f"https://www.youtube.com/watch?v={video_id}"
    ydl_opts: dict[str, Any] = {
        "format": "bestaudio[ext=m4a]/bestaudio[acodec=opus]/bestaudio/best",
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
        "skip_download": True,
        "extract_flat": False,
        "cachedir": False,
        "socket_timeout": 12,
        "retries": 1,
        "extractor_retries": 1,
        "js_runtimes": {"node": {}},
    }
    cookiefile = _get_cookiefile()
    if cookiefile:
        ydl_opts["cookiefile"] = cookiefile

    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False)

    if not info or not info.get("url"):
        raise RuntimeError("No audio stream URL extracted for video.")

    mime_type = _mime_from_ext_or_type(info.get("ext"))
    headers = dict(info.get("http_headers") or {})
    content_length = info.get("filesize") or info.get("filesize_approx")

    return ResolvedStream(
        url=info["url"],
        mime_type=mime_type,
        http_headers=headers,
        content_length=int(content_length) if content_length else None,
        duration=float(info["duration"]) if info.get("duration") else None,
        title=info.get("title"),
        expires_at=time.time() + 1500,
    )


def _extract_via_innertube(video_id: str) -> ResolvedStream:
    session = requests.Session()
    session.cookies.set("SOCS", "CAI", domain=".youtube.com")
    visitor_data = ""
    try:
        html = session.get(
            f"https://www.youtube.com/watch?v={video_id}",
            headers={"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/128.0.0.0 Safari/537.36"},
            timeout=10,
        ).text
        match = re.search(r'"VISITOR_DATA":"([^"]+)"', html)
        if match:
            visitor_data = match.group(1)
    except Exception:
        pass

    for spec in _INNERTUBE_CLIENTS:
        headers = dict(spec["headers"])
        if visitor_data:
            headers["X-Goog-Visitor-Id"] = visitor_data
        resp = session.post(
            "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            headers=headers,
            json={"videoId": video_id, "context": {"client": spec["client"]}},
            timeout=10,
        )
        if resp.status_code != 200 or not resp.text:
            continue
        data = resp.json()
        formats = (data.get("streamingData") or {}).get("adaptiveFormats") or []
        audio_formats = [
            f
            for f in formats
            if str(f.get("mimeType", "")).startswith("audio/") and f.get("url")
        ]
        if not audio_formats:
            continue
        audio_formats.sort(
            key=lambda f: (
                1 if "audio/mp4" in str(f.get("mimeType", "")).lower() else 0,
                int(f.get("bitrate") or 0),
            ),
            reverse=True,
        )
        best = audio_formats[0]
        content_len = best.get("contentLength")
        dur_ms = best.get("approxDurationMs")
        return ResolvedStream(
            url=best["url"],
            mime_type=_mime_from_ext_or_type(None, best.get("mimeType")),
            http_headers={"User-Agent": spec["headers"]["User-Agent"]},
            content_length=int(content_len) if content_len else None,
            duration=float(dur_ms) / 1000.0 if dur_ms else None,
            title=(data.get("videoDetails") or {}).get("title"),
            expires_at=time.time() + 1500,
        )
    raise RuntimeError("Failed InnerTube direct audio fallback.")


def _extract_audio_sync(video_id: str) -> ResolvedStream:
    try:
        return _extract_via_ytdlp(video_id)
    except Exception as primary_exc:
        try:
            return _extract_via_innertube(video_id)
        except Exception:
            raise primary_exc


async def resolve_audio_stream(video_id: str, force_refresh: bool = False) -> ResolvedStream:
    if not force_refresh:
        cached = _cache.get(video_id)
        if cached:
            return cached

    resolved = await asyncio.to_thread(_extract_audio_sync, video_id)
    _cache.set(video_id, resolved)
    return resolved


def invalidate_stream(video_id: str) -> None:
    _cache.invalidate(video_id)


def is_allowed_image_url(url: str) -> bool:
    try:
        parsed = urlparse(url)
    except ValueError:
        return False
    if parsed.scheme != "https" or not parsed.hostname:
        return False
    host = parsed.hostname.lower()
    return any(host == allowed or host.endswith(f".{allowed}") for allowed in ALLOWED_IMAGE_HOSTS)


async def fetch_image_bytes(url: str) -> tuple[bytes, str]:
    if not is_allowed_image_url(url):
        raise ValueError("Image host not allowed.")
    async with httpx.AsyncClient(timeout=15.0, follow_redirects=True) as client:
        resp = await client.get(url, headers={"User-Agent": "Mozilla/5.0"})
        resp.raise_for_status()
        content_type = resp.headers.get("content-type", "image/jpeg")
        return resp.content, content_type
