import React, { useEffect, useState } from "react";
import { Play, Search as SearchIcon } from "lucide-react";
import { api, formatArtists } from "../api/client";
import MediaCard from "./MediaCard";
import TrackRow from "./TrackRow";

const FILTERS = [
  { id: null, label: "All" },
  { id: "songs", label: "Songs" },
  { id: "albums", label: "Albums" },
  { id: "artists", label: "Artists" },
  { id: "playlists", label: "Playlists" },
  { id: "videos", label: "Videos" },
];

export default function SearchView({
  query,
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
  onQuickSearch,
}) {
  const [filter, setFilter] = useState(null);
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!query?.trim()) {
      setResults([]);
      return;
    }
    let cancelled = false;
    setLoading(true);
    setError("");
    api
      .search(query.trim(), filter, 30)
      .then((res) => {
        if (!cancelled) setResults(res.results || []);
      })
      .catch((err) => {
        if (!cancelled) setError(err.message || "Search failed.");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [query, filter]);

  const playable = results.filter((r) => r.videoId);
  const nonPlayable = results.filter((r) => !r.videoId);
  const topHit = results[0];

  if (!query?.trim()) {
    const starterChips = [
      "The Weeknd",
      "Taylor Swift",
      "Arijit Singh",
      "Daft Punk",
      "Lo-Fi Beats",
      "Hans Zimmer",
    ];
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 18, paddingTop: 20 }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <SearchIcon size={26} style={{ color: "var(--accent)" }} />
          <h1 className="section-title" style={{ fontSize: 28 }}>
            Search YouTube Music
          </h1>
        </div>
        <p className="section-sub">
          Type in the search capsule above (or press Ctrl+K) to explore songs, albums, artists, and lyrics.
        </p>
        <div className="chip-row">
          {starterChips.map((term) => (
            <button
              key={term}
              type="button"
              className="liquid-pill"
              onClick={() => onQuickSearch(term)}
              style={{ padding: "8px 16px", fontSize: 13.5, fontWeight: 600 }}
            >
              {term}
            </button>
          ))}
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 22 }}>
      <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", gap: 12 }}>
        <h1 className="section-title" style={{ fontSize: 26 }}>
          Results for &ldquo;{query}&rdquo;
        </h1>
        <div className="chip-row">
          {FILTERS.map((f) => (
            <button
              key={f.label}
              type="button"
              className={`liquid-pill ${filter === f.id ? "liquid-pill-active" : ""}`}
              onClick={() => setFilter(f.id)}
              style={{ padding: "7px 14px", fontSize: 13, fontWeight: 600 }}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      {loading && (
        <div style={{ display: "flex", alignItems: "center", gap: 10, padding: 20 }}>
          <div className="spinner" />
          <span style={{ color: "var(--text-secondary)", fontSize: 14 }}>Searching…</span>
        </div>
      )}

      {error && (
        <div className="liquid-glass" style={{ borderRadius: 20, padding: 18, color: "#fca5a5" }}>
          {error}
        </div>
      )}

      {!loading && !error && results.length === 0 && (
        <div className="liquid-glass" style={{ borderRadius: 20, padding: 22 }}>
          No results matched &ldquo;{query}&rdquo;.
        </div>
      )}

      {!loading && topHit && (
        <section
          className="liquid-glass"
          style={{
            borderRadius: 24,
            padding: 20,
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            gap: 20,
            flexWrap: "wrap",
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 18, minWidth: 0 }}>
            {topHit.thumbnail && (
              <img
                src={topHit.thumbnail}
                alt={topHit.title}
                referrerPolicy="no-referrer"
                style={{
                  width: 92,
                  height: 92,
                  borderRadius: topHit.resultType === "artist" ? 999 : 18,
                  objectFit: "cover",
                  boxShadow: "0 12px 30px rgba(0,0,0,0.35)",
                }}
              />
            )}
            <div style={{ minWidth: 0 }}>
              <div
                style={{
                  fontSize: 11,
                  fontWeight: 700,
                  textTransform: "uppercase",
                  letterSpacing: "0.08em",
                  color: "var(--accent)",
                  marginBottom: 4,
                }}
              >
                Top Result · {topHit.resultType}
              </div>
              <div style={{ fontSize: 22, fontWeight: 800, letterSpacing: "-0.02em" }}>
                {topHit.title}
              </div>
              <div style={{ fontSize: 14, color: "var(--text-secondary)", marginTop: 4 }}>
                {formatArtists(topHit.artists, topHit.subtitle || topHit.year || "")}
              </div>
            </div>
          </div>

          <button
            type="button"
            className="liquid-pill liquid-pill-active"
            onClick={() =>
              topHit.videoId ? onPlayTrack(topHit, playable) : onOpenItem(topHit)
            }
            style={{
              padding: "10px 20px",
              display: "flex",
              alignItems: "center",
              gap: 8,
              fontSize: 14,
              fontWeight: 700,
            }}
          >
            <Play size={16} fill="currentColor" />
            <span>{topHit.videoId ? "Play" : "Open"}</span>
          </button>
        </section>
      )}

      {!loading && playable.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Songs &amp; Videos</h2>
          </div>
          <div className="liquid-glass" style={{ borderRadius: 22, padding: 10 }}>
            <div className="track-list">
              {playable.map((track, idx) => (
                <TrackRow
                  key={`${track.videoId}-${idx}`}
                  track={track}
                  index={idx}
                  isCurrent={currentTrack?.videoId === track.videoId}
                  isPlaying={isPlaying}
                  isFavorite={isFavoriteFn(track.videoId)}
                  onPlay={(t) => onPlayTrack(t, playable)}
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

      {!loading && nonPlayable.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Albums, Artists &amp; Playlists</h2>
          </div>
          <div className="media-grid">
            {nonPlayable.map((item, idx) => (
              <MediaCard
                key={`${item.browseId || item.playlistId || idx}`}
                item={item}
                onOpen={onOpenItem}
                onPlay={(clicked) => onPlayTrack(clicked, playable)}
              />
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
