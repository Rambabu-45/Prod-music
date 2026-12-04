from __future__ import annotations

import asyncio
import time
from dataclasses import dataclass
from typing import Any
from urllib.parse import urlparse

import httpx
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


def _extract_audio_sync(video_id: str) -> ResolvedStream:
    url = f"https://music.youtube.com/watch?v={video_id}"
    ydl_opts: dict[str, Any] = {
        "format": "bestaudio[ext=m4a]/bestaudio[acodec=opus]/bestaudio/best",
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
        "skip_download": True,
        "extract_flat": False,
        "cachedir": False,
    }
    with yt_dlp.YoutubeDL(ydl_opts) as ydl:
        info = ydl.extract_info(url, download=False)

    if not info or not info.get("url"):
        raise RuntimeError("No audio stream URL extracted for video.")

    ext = (info.get("ext") or "m4a").lower()
    mime_map = {
        "m4a": "audio/mp4",
        "mp4": "audio/mp4",
        "webm": "audio/webm",
        "opus": "audio/ogg",
        "mp3": "audio/mpeg",
    }
    mime_type = mime_map.get(ext, "audio/mp4")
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
