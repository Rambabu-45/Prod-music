from __future__ import annotations

import json
import os
import re
import threading
from pathlib import Path
from typing import Any

import requests
import ytmusicapi
from ytmusicapi import OAuthCredentials, YTMusic

BASE_DIR = Path(__file__).resolve().parent
AUTH_DIR = BASE_DIR / ".auth"
AUTH_FILE = AUTH_DIR / "auth.json"
META_FILE = AUTH_DIR / "meta.json"


def _best_thumb(thumbnails: list[dict[str, Any]] | None) -> str | None:
    if not thumbnails:
        return None
    # Prefer the highest-resolution thumbnail and upscale Google lh3 URLs gently
    sorted_thumbs = sorted(
        (t for t in thumbnails if t.get("url")),
        key=lambda t: (t.get("width") or 0) * (t.get("height") or 0),
    )
    if not sorted_thumbs:
        return None
    url = sorted_thumbs[-1]["url"]
    if "googleusercontent.com" in url and "=w" in url:
        base = url.split("=w")[0]
        return f"{base}=w544-h544-l90-rj"
    return url


_LRC_PATTERN = re.compile(r"\[(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?\](.*)")


def _fetch_oembed_meta(video_id: str) -> tuple[str | None, str | None]:
    """Fetch public YouTube oEmbed track title and channel/artist cleanly."""
    try:
        resp = requests.get(
            "https://www.youtube.com/oembed",
            params={"url": f"https://www.youtube.com/watch?v={video_id}", "format": "json"},
            timeout=6,
        )
        if resp.status_code != 200:
            return None, None
        data = resp.json()
        title = (data.get("title") or "").strip() or None
        author = (data.get("author_name") or "").strip()
        if author.endswith(" - Topic"):
            author = author[:-8].strip()
        return title, (author or None)
    except Exception:
        return None, None


def _parse_lrc_lines(synced_lrc: str) -> list[dict[str, Any]]:
    """Convert `[mm:ss.xx] line` LRC text into millisecond-indexed lyric lines."""
    entries: list[tuple[int, str]] = []
    for raw_line in synced_lrc.splitlines():
        match = _LRC_PATTERN.match(raw_line.strip())
        if not match:
            continue
        mins = int(match.group(1))
        secs = int(match.group(2))
        frac = (match.group(3) or "0").ljust(3, "0")[:3]
        start_ms = (mins * 60 + secs) * 1000 + int(frac)
        text = match.group(4).strip()
        if text:
            entries.append((start_ms, text))
    lines: list[dict[str, Any]] = []
    for idx, (start_ms, text) in enumerate(entries):
        end_ms = entries[idx + 1][0] if idx + 1 < len(entries) else start_ms + 4000
        lines.append({"text": text, "startTimeMs": start_ms, "endTimeMs": end_ms})
    return lines


def _fetch_lrclib_lyrics(
    title: str | None, artist: str | None, duration_seconds: int | None
) -> dict[str, Any] | None:
    """Resolve synced or plain lyrics from LRCLIB when YouTube Music /next is gated."""
    if not title:
        return None
    try:
        data: dict[str, Any] | None = None
        if artist:
            params: dict[str, Any] = {"track_name": title, "artist_name": artist}
            if duration_seconds:
                params["duration"] = duration_seconds
            resp = requests.get("https://lrclib.net/api/get", params=params, timeout=8)
            if resp.status_code == 200:
                candidate = resp.json()
                if isinstance(candidate, dict) and (candidate.get("syncedLyrics") or candidate.get("plainLyrics")):
                    data = candidate
        if data is None:
            query = f"{artist} {title}".strip() if artist else title
            resp = requests.get("https://lrclib.net/api/search", params={"q": query}, timeout=8)
            if resp.status_code == 200:
                results = resp.json()
                if isinstance(results, list):
                    for item in results:
                        if isinstance(item, dict) and (item.get("syncedLyrics") or item.get("plainLyrics")):
                            data = item
                            break
        if not data:
            return None
        synced = data.get("syncedLyrics")
        plain = data.get("plainLyrics")
        if isinstance(synced, str) and synced.strip():
            lines = _parse_lrc_lines(synced)
            if lines:
                return {
                    "available": True,
                    "hasTimestamps": True,
                    "lines": lines,
                    "text": plain,
                    "source": "LRCLIB",
                }
        if isinstance(plain, str) and plain.strip():
            return {
                "available": True,
                "hasTimestamps": False,
                "lines": [{"text": ln, "startTimeMs": None, "endTimeMs": None} for ln in plain.splitlines()],
                "text": plain,
                "source": "LRCLIB",
            }
    except Exception:
        return None
    return None


def _norm_artists(artists: list[dict[str, Any]] | None) -> list[dict[str, Any]]:
    if not artists:
        return []
    out = []
    for a in artists:
        if isinstance(a, dict) and a.get("name"):
            out.append({"name": a["name"], "id": a.get("id")})
    return out


def _norm_item(item: dict[str, Any]) -> dict[str, Any] | None:
    if not isinstance(item, dict):
        return None

    video_id = item.get("videoId")
    browse_id = item.get("browseId")
    playlist_id = item.get("playlistId")
    result_type = item.get("resultType")

    if not result_type:
        if video_id:
            result_type = "song"
        elif playlist_id or (browse_id and str(browse_id).startswith(("VL", "PL", "RD"))):
            result_type = "playlist"
        elif browse_id and str(browse_id).startswith("MPRE"):
            result_type = "album"
        elif browse_id and str(browse_id).startswith("UC"):
            result_type = "artist"
        else:
            result_type = "item"

    album_raw = item.get("album")
    album = None
    if isinstance(album_raw, dict) and album_raw.get("name"):
        album = {"name": album_raw["name"], "id": album_raw.get("id")}

    thumbs = item.get("thumbnails") or item.get("thumbnail")
    if isinstance(thumbs, dict):
        thumbs = thumbs.get("thumbnails")

    duration = item.get("duration") or item.get("length")
    duration_seconds = item.get("duration_seconds")
    if duration_seconds is None and isinstance(duration, str) and ":" in duration:
        parts = duration.split(":")
        try:
            secs = 0
            for p in parts:
                secs = secs * 60 + int(p)
            duration_seconds = secs
        except ValueError:
            pass

    artists = _norm_artists(item.get("artists"))
    artist_str = item.get("artist") if isinstance(item.get("artist"), str) else None
    title = (
        item.get("title")
        or item.get("name")
        or artist_str
        or (artists[0]["name"] if result_type == "artist" and artists else None)
        or "Untitled"
    )

    return {
        "resultType": result_type,
        "videoId": video_id,
        "setVideoId": item.get("setVideoId"),
        "browseId": browse_id,
        "playlistId": playlist_id,
        "title": title,
        "subtitle": item.get("subtitle"),
        "artists": artists,
        "album": album,
        "duration": duration,
        "durationSeconds": duration_seconds,
        "views": item.get("views"),
        "subscribers": item.get("subscribers"),
        "rank": item.get("rank"),
        "year": item.get("year"),
        "isExplicit": bool(item.get("isExplicit")),
        "likeStatus": item.get("likeStatus"),
        "thumbnail": _best_thumb(thumbs),
        "category": item.get("category"),
        "params": item.get("params"),
        "feedbackTokens": item.get("feedbackTokens"),
    }


def _norm_list(items: list[dict[str, Any]] | None) -> list[dict[str, Any]]:
    if not items:
        return []
    out = []
    for raw in items:
        norm = _norm_item(raw)
        if norm:
            out.append(norm)
    return out


class YTMusicService:
    """Thread-safe wrapper around ytmusicapi supporting guest & authenticated sessions."""

    def __init__(self) -> None:
        self._lock = threading.RLock()
        self._client: YTMusic | None = None
        self._auth_mode: str = "guest"
        self._init_client()

    def _init_client(self) -> None:
        with self._lock:
            if AUTH_FILE.exists():
                try:
                    meta = {}
                    if META_FILE.exists():
                        meta = json.loads(META_FILE.read_text(encoding="utf-8"))
                    mode = meta.get("mode", "browser")
                    if mode == "oauth" and meta.get("client_id") and meta.get("client_secret"):
                        creds = OAuthCredentials(
                            client_id=meta["client_id"],
                            client_secret=meta["client_secret"],
                        )
                        self._client = YTMusic(str(AUTH_FILE), oauth_credentials=creds)
                        self._auth_mode = "oauth"
                    else:
                        self._client = YTMusic(str(AUTH_FILE))
                        self._auth_mode = mode
                    return
                except Exception:
                    # Fall back to guest mode if saved credentials are invalid
                    pass
            self._client = YTMusic()
            self._auth_mode = "guest"

    @property
    def client(self) -> YTMusic:
        with self._lock:
            if self._client is None:
                self._init_client()
            assert self._client is not None
            return self._client

    def get_auth_status(self) -> dict[str, Any]:
        with self._lock:
            authenticated = self._auth_mode != "guest" and AUTH_FILE.exists()
            account_info = None
            if authenticated:
                try:
                    info = self.client.get_account_info()
                    account_info = {
                        "accountName": info.get("accountName"),
                        "channelHandle": info.get("channelHandle"),
                        "accountPhotoUrl": info.get("accountPhotoUrl"),
                    }
                except Exception:
                    account_info = None
            return {
                "authenticated": authenticated,
                "mode": self._auth_mode,
                "account": account_info,
            }

    def setup_browser_headers(self, headers_raw: str) -> dict[str, Any]:
        AUTH_DIR.mkdir(parents=True, exist_ok=True)
        stripped = headers_raw.strip()
        if not stripped:
            raise ValueError("Headers input cannot be empty.")

        # Allow either JSON content directly or raw HTTP request headers text
        if stripped.startswith("{"):
            parsed = json.loads(stripped)
            if not isinstance(parsed, dict) or not parsed.get("cookie"):
                raise ValueError("JSON auth must be an object containing a 'cookie' field.")
            AUTH_FILE.write_text(json.dumps(parsed, indent=2), encoding="utf-8")
        else:
            ytmusicapi.setup(filepath=str(AUTH_FILE), headers_raw=stripped)

        META_FILE.write_text(json.dumps({"mode": "browser"}), encoding="utf-8")
        self._init_client()
        status = self.get_auth_status()
        if not status["authenticated"]:
            raise ValueError("Failed to initialize authenticated session.")
        # Verify with a lightweight authenticated call
        try:
            self.client.get_library_playlists(limit=1)
        except Exception as exc:
            self.sign_out()
            raise ValueError(f"Credentials rejected by YouTube Music: {exc}") from exc
        return self.get_auth_status()

    def setup_oauth_json(
        self, oauth_json: str, client_id: str | None = None, client_secret: str | None = None
    ) -> dict[str, Any]:
        AUTH_DIR.mkdir(parents=True, exist_ok=True)
        parsed = json.loads(oauth_json)
        if not isinstance(parsed, dict) or "access_token" not in parsed:
            raise ValueError("OAuth JSON must contain 'access_token'.")
        AUTH_FILE.write_text(json.dumps(parsed, indent=2), encoding="utf-8")
        meta: dict[str, Any] = {"mode": "oauth"}
        if client_id and client_secret:
            meta["client_id"] = client_id.strip()
            meta["client_secret"] = client_secret.strip()
        META_FILE.write_text(json.dumps(meta), encoding="utf-8")
        self._init_client()
        try:
            self.client.get_library_playlists(limit=1)
        except Exception as exc:
            self.sign_out()
            raise ValueError(f"OAuth credentials rejected by YouTube Music: {exc}") from exc
        return self.get_auth_status()

    def sign_out(self) -> dict[str, Any]:
        with self._lock:
            for path in (AUTH_FILE, META_FILE):
                if path.exists():
                    os.remove(path)
            self._client = YTMusic()
            self._auth_mode = "guest"
            return self.get_auth_status()

    def get_home(self, limit: int = 8) -> dict[str, Any]:
        shelves: list[dict[str, Any]] = []
        try:
            raw_shelves = self.client.get_home(limit=limit) or []
            for shelf in raw_shelves:
                contents = _norm_list(shelf.get("contents"))
                if contents:
                    shelves.append(
                        {
                            "title": shelf.get("title") or "Featured",
                            "contents": contents,
                        }
                    )
        except Exception:
            shelves = []
        return {"shelves": shelves}

    def get_charts(self, country: str = "ZZ") -> dict[str, Any]:
        raw = self.client.get_charts(country=country) or {}
        sections: list[dict[str, Any]] = []

        # Collect chart playlists and also surface playable tracks from the top chart playlist
        chart_playlist_id: str | None = None
        for key, label in (
            ("songs", "Top Songs"),
            ("trending", "Trending Now"),
            ("videos", "Top Music Charts"),
            ("genres", "Genres"),
            ("artists", "Top Artists"),
        ):
            section = raw.get(key)
            items_raw: list[dict[str, Any]] | None = None
            playlist_id: str | None = None
            if isinstance(section, list) and section:
                items_raw = section
            elif isinstance(section, dict) and section.get("items"):
                items_raw = section["items"]
                playlist_id = section.get("playlist")

            if items_raw:
                normed = _norm_list(items_raw)
                if key in ("videos", "songs", "trending") and not chart_playlist_id:
                    first_pl = next((it.get("playlistId") for it in normed if it.get("playlistId")), None)
                    chart_playlist_id = playlist_id or first_pl
                sections.append(
                    {
                        "key": key,
                        "title": label,
                        "playlist": playlist_id,
                        "items": normed,
                    }
                )

        if chart_playlist_id and not any(s["key"] == "songs" for s in sections):
            try:
                pl = self.client.get_playlist(chart_playlist_id, limit=25)
                tracks = _norm_list(pl.get("tracks"))
                if tracks:
                    sections.insert(
                        0,
                        {
                            "key": "songs",
                            "title": pl.get("title") or "Top Tracks",
                            "playlist": chart_playlist_id,
                            "items": tracks,
                        },
                    )
            except Exception:
                pass

        return {
            "country": country,
            "countries": raw.get("countries", {}),
            "sections": sections,
        }

    def get_mood_categories(self) -> dict[str, Any]:
        raw = self.client.get_mood_categories() or {}
        categories = []
        for title, items in raw.items():
            categories.append(
                {
                    "title": title,
                    "items": [
                        {"title": it.get("title"), "params": it.get("params")}
                        for it in (items or [])
                        if it.get("params")
                    ],
                }
            )
        return {"categories": categories}

    def get_mood_playlists(self, params: str) -> dict[str, Any]:
        raw = self.client.get_mood_playlists(params) or []
        return {"playlists": _norm_list(raw)}

    def search(self, query: str, filter_type: str | None = None, limit: int = 25) -> dict[str, Any]:
        raw = self.client.search(query=query, filter=filter_type, limit=limit) or []
        results = _norm_list(raw)
        suggestions: list[str] = []
        try:
            suggestions = self.client.get_search_suggestions(query) or []
        except Exception:
            suggestions = []
        return {
            "query": query,
            "filter": filter_type,
            "results": results,
            "suggestions": suggestions,
        }

    def get_suggestions(self, query: str) -> dict[str, Any]:
        return {"suggestions": self.client.get_search_suggestions(query) or []}

    def get_album(self, browse_id: str) -> dict[str, Any]:
        raw = self.client.get_album(browse_id)
        tracks = _norm_list(raw.get("tracks"))
        album_thumb = _best_thumb(raw.get("thumbnails"))
        for idx, track in enumerate(tracks, start=1):
            track["trackNumber"] = idx
            if not track.get("thumbnail"):
                track["thumbnail"] = album_thumb
            if not track.get("album"):
                track["album"] = {"name": raw.get("title"), "id": browse_id}
        return {
            "browseId": browse_id,
            "title": raw.get("title"),
            "type": raw.get("type"),
            "description": raw.get("description"),
            "year": raw.get("year"),
            "trackCount": raw.get("trackCount") or len(tracks),
            "duration": raw.get("duration"),
            "audioPlaylistId": raw.get("audioPlaylistId"),
            "likeStatus": raw.get("likeStatus"),
            "artists": _norm_artists(raw.get("artists")),
            "thumbnail": album_thumb,
            "tracks": tracks,
        }

    def get_playlist(self, playlist_id: str, limit: int = 100) -> dict[str, Any]:
        raw = self.client.get_playlist(playlist_id, limit=limit)
        tracks = _norm_list(raw.get("tracks"))
        return {
            "id": raw.get("id") or playlist_id,
            "title": raw.get("title"),
            "description": raw.get("description"),
            "privacy": raw.get("privacy"),
            "author": raw.get("author"),
            "year": raw.get("year"),
            "trackCount": raw.get("trackCount") or len(tracks),
            "duration": raw.get("duration"),
            "owned": bool(raw.get("owned")),
            "thumbnail": _best_thumb(raw.get("thumbnails")),
            "tracks": tracks,
        }

    def get_artist(self, channel_id: str) -> dict[str, Any]:
        raw = self.client.get_artist(channel_id)
        songs_section = raw.get("songs") or {}
        albums_section = raw.get("albums") or {}
        singles_section = raw.get("singles") or {}
        videos_section = raw.get("videos") or {}
        related_section = raw.get("related") or {}
        return {
            "channelId": raw.get("channelId") or channel_id,
            "name": raw.get("name"),
            "description": raw.get("description"),
            "views": raw.get("views"),
            "subscribers": raw.get("subscribers"),
            "subscribed": bool(raw.get("subscribed")),
            "shuffleId": raw.get("shuffleId"),
            "radioId": raw.get("radioId"),
            "thumbnail": _best_thumb(raw.get("thumbnails")),
            "songsBrowseId": songs_section.get("browseId"),
            "songs": _norm_list(songs_section.get("results")),
            "albums": _norm_list(albums_section.get("results")),
            "singles": _norm_list(singles_section.get("results")),
            "videos": _norm_list(videos_section.get("results")),
            "related": _norm_list(related_section.get("results")),
        }

    def get_watch_playlist(
        self,
        video_id: str | None = None,
        playlist_id: str | None = None,
        radio: bool = False,
        shuffle: bool = False,
        limit: int = 25,
    ) -> dict[str, Any]:
        try:
            raw = self.client.get_watch_playlist(
                videoId=video_id,
                playlistId=playlist_id,
                radio=radio,
                shuffle=shuffle,
                limit=limit,
            )
            return {
                "playlistId": raw.get("playlistId"),
                "lyricsId": raw.get("lyrics"),
                "tracks": _norm_list(raw.get("tracks")),
            }
        except Exception:
            fallback_tracks: list[dict[str, Any]] = []
            if playlist_id and not playlist_id.startswith("RDAMVM"):
                try:
                    fallback_tracks = self.get_playlist(playlist_id, limit=limit).get("tracks") or []
                except Exception:
                    fallback_tracks = []
            if not fallback_tracks and video_id:
                title, artist = _fetch_oembed_meta(video_id)
                query = f"{artist or ''} {title or ''}".strip()
                if query:
                    try:
                        search_res = self.search(query=query, filter_type="songs", limit=limit)
                        fallback_tracks = [t for t in search_res.get("results", []) if t.get("videoId")]
                    except Exception:
                        fallback_tracks = []
            return {
                "playlistId": playlist_id,
                "lyricsId": None,
                "tracks": fallback_tracks,
            }

    def get_lyrics_for_track(
        self,
        video_id: str,
        title: str | None = None,
        artist: str | None = None,
        duration_seconds: int | None = None,
    ) -> dict[str, Any]:
        try:
            watch = self.client.get_watch_playlist(videoId=video_id, limit=1)
            lyrics_id = watch.get("lyrics")
            if lyrics_id:
                try:
                    raw = self.client.get_lyrics(lyrics_id, timestamps=True)
                except TypeError:
                    raw = self.client.get_lyrics(lyrics_id)
                if raw:
                    has_ts = bool(raw.get("hasTimestamps"))
                    lyrics_body = raw.get("lyrics")
                    lines = []
                    plain_text = None

                    if has_ts and isinstance(lyrics_body, list):
                        for entry in lyrics_body:
                            if hasattr(entry, "text"):
                                lines.append(
                                    {
                                        "text": entry.text,
                                        "startTimeMs": getattr(entry, "start_time", 0),
                                        "endTimeMs": getattr(entry, "end_time", 0),
                                    }
                                )
                            elif isinstance(entry, dict):
                                lines.append(
                                    {
                                        "text": entry.get("text", ""),
                                        "startTimeMs": entry.get("start_time", entry.get("startTimeMs", 0)),
                                        "endTimeMs": entry.get("end_time", entry.get("endTimeMs", 0)),
                                    }
                                )
                    elif isinstance(lyrics_body, str):
                        plain_text = lyrics_body
                        lines = [{"text": ln, "startTimeMs": None, "endTimeMs": None} for ln in lyrics_body.splitlines()]

                    if lines:
                        return {
                            "available": True,
                            "hasTimestamps": has_ts and any(l["startTimeMs"] is not None for l in lines),
                            "lines": lines,
                            "text": plain_text,
                            "source": raw.get("source"),
                        }
        except Exception:
            pass

        resolved_title, resolved_artist = title, artist
        if not resolved_title or not resolved_artist:
            oe_title, oe_artist = _fetch_oembed_meta(video_id)
            resolved_title = resolved_title or oe_title
            resolved_artist = resolved_artist or oe_artist
        lrclib = _fetch_lrclib_lyrics(resolved_title, resolved_artist, duration_seconds)
        if lrclib:
            return lrclib

        return {"available": False, "hasTimestamps": False, "lines": [], "text": None, "source": None}

    # Authenticated Library Endpoints
    def _require_auth(self) -> None:
        if self._auth_mode == "guest":
            raise PermissionError("YouTube Music account authentication required.")

    def get_library_overview(self) -> dict[str, Any]:
        self._require_auth()
        playlists = _norm_list(self.client.get_library_playlists(limit=50))
        songs = _norm_list(self.client.get_library_songs(limit=50))
        albums = _norm_list(self.client.get_library_albums(limit=50))
        artists = _norm_list(self.client.get_library_artists(limit=50))
        liked = []
        try:
            liked_raw = self.client.get_liked_songs(limit=50)
            liked = _norm_list(liked_raw.get("tracks"))
        except Exception:
            liked = []
        history = []
        try:
            history = _norm_list(self.client.get_history())
        except Exception:
            history = []
        return {
            "playlists": playlists,
            "songs": songs,
            "albums": albums,
            "artists": artists,
            "liked": liked,
            "history": history,
        }

    def rate_song(self, video_id: str, rating: str) -> dict[str, Any]:
        self._require_auth()
        res = self.client.rate_song(video_id, rating)
        return {"ok": True, "rating": rating, "raw": res}

    def create_playlist(
        self, title: str, description: str = "", privacy: str = "PRIVATE", video_ids: list[str] | None = None
    ) -> dict[str, Any]:
        self._require_auth()
        playlist_id = self.client.create_playlist(
            title=title,
            description=description,
            privacy_status=privacy,
            video_ids=video_ids,
        )
        return {"playlistId": playlist_id}

    def add_playlist_items(self, playlist_id: str, video_ids: list[str]) -> dict[str, Any]:
        self._require_auth()
        res = self.client.add_playlist_items(playlistId=playlist_id, videoIds=video_ids)
        return {"ok": True, "result": res}
