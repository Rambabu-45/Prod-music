import React, { useEffect, useState } from "react";
import { Play, Radio, Shuffle } from "lucide-react";
import { api, formatArtists } from "../api/client";
import MediaCard from "./MediaCard";
import TrackRow from "./TrackRow";

export default function DetailView({
  target, // { type: "album"|"playlist"|"artist"|"localPlaylist", id, title?, autoPlay? }
  localPlaylists,
  currentTrack,
  isPlaying,
  isFavoriteFn,
  onPlayTrack,
  onOpenItem,
  onToggleFavorite,
  onAddToQueue,
  onAddToPlaylist,
  onStartRadio,
  onOpenArtist,
  onOpenAlbum,
}) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!target) return;
    let cancelled = false;

    if (target.type === "localPlaylist") {
      const found = localPlaylists.find((p) => p.id === target.id);
      setData(
        found
          ? {
              title: found.title,
              description: "Saved locally in your browser",
              thumbnail: found.tracks?.[0]?.thumbnail || null,
              tracks: found.tracks || [],
              trackCount: found.tracks?.length || 0,
            }
          : null
      );
      setLoading(false);
      return;
    }

    setLoading(true);
    setError("");
    const fetcher =
      target.type === "album"
        ? api.getAlbum(target.id)
        : target.type === "artist"
        ? api.getArtist(target.id)
        : api.getPlaylist(target.id);

    fetcher
      .then((res) => {
        if (cancelled) return;
        setData(res);
        if (target.autoPlay) {
          const list = res.tracks || res.songs || [];
          if (list[0]?.videoId) {
            onPlayTrack(list[0], list);
          }
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Could not load details.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [target, localPlaylists]);

  if (loading) {
    return (
      <div style={{ display: "grid", placeItems: "center", minHeight: 300 }}>
        <div className="spinner" style={{ width: 28, height: 28 }} />
      </div>
    );
  }

  if (error || !data) {
    return (
      <div className="liquid-glass" style={{ borderRadius: 22, padding: 22 }}>
        {error || "Item not found."}
      </div>
    );
  }

  const isArtist = target.type === "artist";
  const tracks = (isArtist ? data.songs : data.tracks) || [];
  const title = isArtist ? data.name : data.title;
  const subtitle = isArtist
    ? [data.subscribers && `${data.subscribers} subscribers`, data.views]
        .filter(Boolean)
        .join(" · ")
    : [
        data.type || (target.type === "playlist" ? "Playlist" : "Album"),
        data.artists?.length ? formatArtists(data.artists) : data.author?.name,
        data.year,
        data.trackCount ? `${data.trackCount} tracks` : null,
        data.duration,
      ]
        .filter(Boolean)
        .join(" · ");

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 28 }}>
      <section
        className="liquid-glass"
        style={{
          borderRadius: 28,
          padding: 26,
          display: "flex",
          flexWrap: "wrap",
          gap: 26,
          alignItems: "center",
        }}
      >
        {data.thumbnail && (
          <img
            src={data.thumbnail}
            alt={title}
            referrerPolicy="no-referrer"
            style={{
              width: 210,
              height: 210,
              borderRadius: isArtist ? 999 : 22,
              objectFit: "cover",
              boxShadow: "0 20px 50px rgba(0,0,0,0.42)",
            }}
          />
        )}

        <div style={{ flex: 1, minWidth: 240, display: "flex", flexDirection: "column", gap: 10 }}>
          <div
            style={{
              fontSize: 12,
              fontWeight: 700,
              textTransform: "uppercase",
              letterSpacing: "0.08em",
              color: "var(--accent)",
            }}
          >
            {target.type === "localPlaylist" ? "Local Playlist" : target.type}
          </div>

          <h1 style={{ fontSize: 34, fontWeight: 800, letterSpacing: "-0.03em", lineHeight: 1.12 }}>
            {title}
          </h1>

          {subtitle && (
            <div style={{ fontSize: 14.5, color: "var(--text-secondary)" }}>{subtitle}</div>
          )}

          {data.description && (
            <p
              style={{
                fontSize: 13.5,
                color: "var(--text-tertiary)",
                maxWidth: 680,
                display: "-webkit-box",
                WebkitLineClamp: 3,
                WebkitBoxOrient: "vertical",
                overflow: "hidden",
              }}
            >
              {data.description}
            </p>
          )}

          <div style={{ display: "flex", flexWrap: "wrap", gap: 10, marginTop: 8 }}>
            {tracks.length > 0 && (
              <>
                <button
                  type="button"
                  className="liquid-pill liquid-pill-active"
                  onClick={() => onPlayTrack(tracks[0], tracks)}
                  style={{
                    padding: "10px 22px",
                    display: "flex",
                    alignItems: "center",
                    gap: 8,
                    fontSize: 14,
                    fontWeight: 700,
                  }}
                >
                  <Play size={16} fill="currentColor" />
                  <span>Play</span>
                </button>

                <button
                  type="button"
                  className="liquid-pill"
                  onClick={() => {
                    const playable = tracks.filter((t) => t.videoId);
                    if (!playable.length) return;
                    const rand = playable[Math.floor(Math.random() * playable.length)];
                    onPlayTrack(rand, playable);
                  }}
                  style={{
                    padding: "10px 18px",
                    display: "flex",
                    alignItems: "center",
                    gap: 8,
                    fontSize: 14,
                    fontWeight: 600,
                  }}
                >
                  <Shuffle size={15} />
                  <span>Shuffle</span>
                </button>
              </>
            )}

            {tracks[0]?.videoId && (
              <button
                type="button"
                className="liquid-pill"
                onClick={() => onStartRadio(tracks[0])}
                style={{
                  padding: "10px 18px",
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                  fontSize: 14,
                  fontWeight: 600,
                }}
              >
                <Radio size={15} />
                <span>Station</span>
              </button>
            )}
          </div>
        </div>
      </section>

      {tracks.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">{isArtist ? "Top Songs" : "Tracks"}</h2>
          </div>
          <div className="liquid-glass" style={{ borderRadius: 22, padding: 10 }}>
            <div className="track-list">
              {tracks.map((track, idx) => (
                <TrackRow
                  key={`${track.videoId || idx}-${idx}`}
                  track={track}
                  index={idx}
                  isCurrent={currentTrack?.videoId === track.videoId}
                  isPlaying={isPlaying}
                  isFavorite={isFavoriteFn(track.videoId)}
                  onPlay={(t) => onPlayTrack(t, tracks)}
                  onToggleFavorite={onToggleFavorite}
                  onAddToQueue={onAddToQueue}
                  onAddToPlaylist={onAddToPlaylist}
                  onStartRadio={onStartRadio}
                  onOpenAlbum={onOpenAlbum}
                  onOpenArtist={onOpenArtist}
                />
              ))}
            </div>
          </div>
        </section>
      )}

      {isArtist && data.albums?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Albums</h2>
          </div>
          <div className="media-grid">
            {data.albums.map((alb, idx) => (
              <MediaCard
                key={`${alb.browseId || idx}`}
                item={{ ...alb, resultType: "album" }}
                onOpen={onOpenItem}
              />
            ))}
          </div>
        </section>
      )}

      {isArtist && data.singles?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Singles &amp; EPs</h2>
          </div>
          <div className="media-grid">
            {data.singles.map((s, idx) => (
              <MediaCard
                key={`${s.browseId || idx}`}
                item={{ ...s, resultType: "album" }}
                onOpen={onOpenItem}
              />
            ))}
          </div>
        </section>
      )}

      {isArtist && data.related?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Fans Also Like</h2>
          </div>
          <div className="media-grid">
            {data.related.map((rel, idx) => (
              <MediaCard
                key={`${rel.browseId || idx}`}
                item={{ ...rel, resultType: "artist" }}
                onOpen={onOpenItem}
              />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
