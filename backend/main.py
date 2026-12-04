from __future__ import annotations

import asyncio
import re
from collections.abc import AsyncIterator, Callable
from contextlib import asynccontextmanager
from typing import Any, TypeVar

import httpx
from fastapi import FastAPI, HTTPException, Query, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import Response, StreamingResponse
from pydantic import BaseModel

from stream_service import (
    fetch_image_bytes,
    invalidate_stream,
    resolve_audio_stream,
)
from yt_service import YTMusicService

T = TypeVar("T")

yt_service = YTMusicService()


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    """Manage shared HTTP client lifecycle for audio stream proxying."""
    app.state.http_client = httpx.AsyncClient(
        timeout=httpx.Timeout(30.0, connect=10.0),
        follow_redirects=True,
    )
    try:
        yield
    finally:
        await app.state.http_client.aclose()


app = FastAPI(title="Liquid Glass Music API", version="1.0.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origin_regex=r"https?://.*",
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


async def _run_yt(fn: Callable[..., T], *args: Any, **kwargs: Any) -> T:
    """Execute synchronous ytmusicapi calls in a worker thread with uniform HTTP error mapping."""
    try:
        return await asyncio.to_thread(fn, *args, **kwargs)
    except PermissionError as exc:
        raise HTTPException(status_code=401, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"YouTube Music request failed: {exc}") from exc


class BrowserAuthRequest(BaseModel):
    headers_raw: str


class OAuthAuthRequest(BaseModel):
    oauth_json: str
    client_id: str | None = None
    client_secret: str | None = None


class RateSongRequest(BaseModel):
    videoId: str
    rating: str


class CreatePlaylistRequest(BaseModel):
    title: str
    description: str = ""
    privacy: str = "PRIVATE"
    videoIds: list[str] | None = None


class AddPlaylistItemsRequest(BaseModel):
    videoIds: list[str]


@app.get("/api/health")
async def health() -> dict[str, Any]:
    return {"status": "ok", "auth": await _run_yt(yt_service.get_auth_status)}


@app.get("/api/auth/status")
async def auth_status() -> dict[str, Any]:
    return await _run_yt(yt_service.get_auth_status)


@app.post("/api/auth/browser")
async def auth_browser(payload: BrowserAuthRequest) -> dict[str, Any]:
    return await _run_yt(yt_service.setup_browser_headers, payload.headers_raw)


@app.post("/api/auth/oauth")
async def auth_oauth(payload: OAuthAuthRequest) -> dict[str, Any]:
    return await _run_yt(
        yt_service.setup_oauth_json,
        payload.oauth_json,
        payload.client_id,
        payload.client_secret,
    )


@app.post("/api/auth/signout")
async def auth_signout() -> dict[str, Any]:
    return await _run_yt(yt_service.sign_out)


@app.get("/api/home")
async def get_home(limit: int = Query(default=8, ge=1, le=20)) -> dict[str, Any]:
    return await _run_yt(yt_service.get_home, limit)


@app.get("/api/charts")
async def get_charts(country: str = Query(default="ZZ", min_length=2, max_length=4)) -> dict[str, Any]:
    return await _run_yt(yt_service.get_charts, country)


@app.get("/api/moods")
async def get_moods() -> dict[str, Any]:
    return await _run_yt(yt_service.get_mood_categories)


@app.get("/api/moods/playlists")
async def get_mood_playlists(params: str = Query(..., min_length=1)) -> dict[str, Any]:
    return await _run_yt(yt_service.get_mood_playlists, params)


@app.get("/api/search")
async def search(
    q: str = Query(..., min_length=1),
    filter: str | None = Query(default=None),
    limit: int = Query(default=25, ge=1, le=50),
) -> dict[str, Any]:
    valid_filters = {
        None,
        "songs",
        "videos",
        "albums",
        "artists",
        "playlists",
        "community_playlists",
        "featured_playlists",
    }
    if filter not in valid_filters:
        raise HTTPException(status_code=400, detail="Unsupported search filter.")
    return await _run_yt(yt_service.search, q, filter, limit)


@app.get("/api/suggestions")
async def suggestions(q: str = Query(..., min_length=1)) -> dict[str, Any]:
    return await _run_yt(yt_service.get_suggestions, q)


@app.get("/api/album/{browse_id}")
async def get_album(browse_id: str) -> dict[str, Any]:
    return await _run_yt(yt_service.get_album, browse_id)


@app.get("/api/playlist/{playlist_id}")
async def get_playlist(playlist_id: str, limit: int = Query(default=100, ge=1, le=200)) -> dict[str, Any]:
    return await _run_yt(yt_service.get_playlist, playlist_id, limit)


@app.get("/api/artist/{channel_id}")
async def get_artist(channel_id: str) -> dict[str, Any]:
    return await _run_yt(yt_service.get_artist, channel_id)


@app.get("/api/watch")
async def get_watch(
    video_id: str | None = Query(default=None),
    playlist_id: str | None = Query(default=None),
    radio: bool = Query(default=False),
    shuffle: bool = Query(default=False),
    limit: int = Query(default=25, ge=1, le=50),
) -> dict[str, Any]:
    if not video_id and not playlist_id:
        raise HTTPException(status_code=400, detail="Provide either video_id or playlist_id.")
    return await _run_yt(
        yt_service.get_watch_playlist,
        video_id,
        playlist_id,
        radio,
        shuffle,
        limit,
    )


@app.get("/api/lyrics/{video_id}")
async def get_lyrics(
    video_id: str,
    title: str | None = Query(default=None),
    artist: str | None = Query(default=None),
    duration: int | None = Query(default=None, ge=1),
) -> dict[str, Any]:
    return await _run_yt(yt_service.get_lyrics_for_track, video_id, title, artist, duration)


@app.get("/api/library")
async def get_library() -> dict[str, Any]:
    return await _run_yt(yt_service.get_library_overview)


@app.post("/api/library/rate")
async def rate_song(payload: RateSongRequest) -> dict[str, Any]:
    if payload.rating not in {"LIKE", "DISLIKE", "INDIFFERENT"}:
        raise HTTPException(status_code=400, detail="rating must be LIKE, DISLIKE, or INDIFFERENT.")
    return await _run_yt(yt_service.rate_song, payload.videoId, payload.rating)


@app.post("/api/library/playlists")
async def create_playlist(payload: CreatePlaylistRequest) -> dict[str, Any]:
    return await _run_yt(
        yt_service.create_playlist,
        payload.title,
        payload.description,
        payload.privacy,
        payload.videoIds,
    )


@app.post("/api/library/playlists/{playlist_id}/items")
async def add_playlist_items(playlist_id: str, payload: AddPlaylistItemsRequest) -> dict[str, Any]:
    return await _run_yt(yt_service.add_playlist_items, playlist_id, payload.videoIds)


@app.get("/api/artwork")
async def proxy_artwork(url: str = Query(..., min_length=10)) -> Response:
    """Proxy whitelisted YouTube/Google album art so frontend canvas palette extraction avoids CORS taint."""
    try:
        data, content_type = await fetch_image_bytes(url)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Failed to fetch artwork: {exc}") from exc

    return Response(
        content=data,
        media_type=content_type,
        headers={"Cache-Control": "public, max-age=86400"},
    )


@app.get("/api/stream/{video_id}")
async def stream_audio(video_id: str, request: Request) -> StreamingResponse:
    """Resolve audio via yt-dlp and stream bytes with Range support for HTML5 <audio>."""
    if not video_id or not re.fullmatch(r"[A-Za-z0-9_-]{6,20}", video_id):
        raise HTTPException(status_code=400, detail="Invalid video_id.")

    client: httpx.AsyncClient = request.app.state.http_client
    range_header = request.headers.get("range")

    async def _open_upstream(force_refresh: bool = False) -> tuple[httpx.Response, str]:
        resolved = await resolve_audio_stream(video_id, force_refresh=force_refresh)
        upstream_headers = {
            k: v
            for k, v in resolved.http_headers.items()
            if k.lower() in {"user-agent", "accept", "accept-language", "referer", "origin"}
        }
        if range_header:
            upstream_headers["Range"] = range_header
        req = client.build_request("GET", resolved.url, headers=upstream_headers)
        resp = await client.send(req, stream=True)
        return resp, resolved.mime_type

    try:
        upstream_resp, mime_type = await _open_upstream(force_refresh=False)
        if upstream_resp.status_code in {401, 403, 410}:
            await upstream_resp.aclose()
            invalidate_stream(video_id)
            upstream_resp, mime_type = await _open_upstream(force_refresh=True)
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"Stream resolution failed: {exc}") from exc

    if upstream_resp.status_code >= 400:
        status_code = upstream_resp.status_code
        await upstream_resp.aclose()
        raise HTTPException(status_code=502, detail=f"Upstream audio rejected ({status_code}).")

    response_headers: dict[str, str] = {
        "Accept-Ranges": "bytes",
        "Cache-Control": "no-store",
    }
    for header_name in ("content-length", "content-range", "content-type"):
        if header_name in upstream_resp.headers:
            response_headers[header_name.title()] = upstream_resp.headers[header_name]

    media_type = upstream_resp.headers.get("content-type") or mime_type

    async def _iter_bytes() -> AsyncIterator[bytes]:
        try:
            async for chunk in upstream_resp.aiter_bytes(chunk_size=65536):
                yield chunk
        finally:
            await upstream_resp.aclose()

    return StreamingResponse(
        _iter_bytes(),
        status_code=upstream_resp.status_code,
        headers=response_headers,
        media_type=media_type,
    )
