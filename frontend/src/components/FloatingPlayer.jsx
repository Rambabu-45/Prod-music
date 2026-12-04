import React from "react";
import {
  Disc3,
  Heart,
  ListMusic,
  Maximize2,
  Mic2,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
  Volume2,
  VolumeX,
} from "lucide-react";
import { formatArtists, formatTime } from "../api/client";

export default function FloatingPlayer({
  player,
  isFavorite,
  onToggleFavorite,
  onOpenAlbum,
  onOpenArtist,
  onOpenOverlay,
}) {
  const {
    currentTrack,
    isPlaying,
    isBuffering,
    currentTime,
    duration,
    volume,
    muted,
    shuffle,
    repeat,
    engine,
    statusMessage,
    togglePlayPause,
    nextTrack,
    prevTrack,
    seekTo,
    setVolume,
    toggleMute,
    setShuffle,
    cycleRepeat,
  } = player;

  const effectiveDuration = duration || currentTrack?.durationSeconds || 0;
  const pct =
    effectiveDuration > 0 ? Math.min(100, (currentTime / effectiveDuration) * 100) : 0;

  return (
    <div className="floating-player-wrap">
      <div className="floating-player liquid-glass-elevated">
        {/* Left: Track identity */}
        <div style={{ display: "flex", alignItems: "center", gap: 12, minWidth: 0 }}>
          <button
            type="button"
            onClick={() => currentTrack && onOpenOverlay("lyrics")}
            style={{
              width: 48,
              height: 48,
              borderRadius: 12,
              overflow: "hidden",
              flexShrink: 0,
              background: "rgba(255,255,255,0.08)",
              boxShadow: "0 8px 20px rgba(0,0,0,0.32)",
              display: "grid",
              placeItems: "center",
            }}
          >
            {currentTrack?.thumbnail ? (
              <img
                src={currentTrack.thumbnail}
                alt={currentTrack.title}
                referrerPolicy="no-referrer"
                style={{ width: "100%", height: "100%", objectFit: "cover" }}
              />
            ) : (
              <Disc3 size={22} style={{ color: "var(--text-tertiary)" }} />
            )}
          </button>

          <div style={{ minWidth: 0, flex: 1 }}>
            <div
              style={{
                fontSize: 14,
                fontWeight: 700,
                whiteSpace: "nowrap",
                overflow: "hidden",
                textOverflow: "ellipsis",
                cursor: currentTrack ? "pointer" : "default",
              }}
              onClick={() =>
                currentTrack?.album?.id
                  ? onOpenAlbum(currentTrack.album.id)
                  : currentTrack && onOpenOverlay("lyrics")
              }
            >
              {currentTrack ? currentTrack.title : "Not Playing"}
            </div>
            <div
              style={{
                fontSize: 12,
                color: "var(--text-secondary)",
                whiteSpace: "nowrap",
                overflow: "hidden",
                textOverflow: "ellipsis",
              }}
            >
              {currentTrack ? (
                currentTrack.artists?.[0]?.id ? (
                  <button
                    type="button"
                    onClick={() => onOpenArtist(currentTrack.artists[0].id)}
                    style={{ color: "inherit" }}
                  >
                    {formatArtists(currentTrack.artists, currentTrack.subtitle)}
                  </button>
                ) : (
                  formatArtists(currentTrack.artists, currentTrack.subtitle)
                )
              ) : (
                "Pick any song to start listening"
              )}
            </div>
            {statusMessage && (
              <div style={{ fontSize: 10.5, color: "#fbbf24", marginTop: 1 }}>
                {statusMessage}
              </div>
            )}
          </div>

          {currentTrack && (
            <button
              type="button"
              onClick={() => onToggleFavorite(currentTrack)}
              title={isFavorite ? "Remove from Favorites" : "Add to Favorites"}
              style={{
                padding: 6,
                borderRadius: 999,
                color: isFavorite ? "var(--accent)" : "var(--text-tertiary)",
                flexShrink: 0,
              }}
            >
              <Heart size={16} fill={isFavorite ? "currentColor" : "none"} />
            </button>
          )}
        </div>

        {/* Center: Transport + Scrubber */}
        <div style={{ display: "flex", flexDirection: "column", gap: 6, minWidth: 0 }}>
          <div style={{ display: "flex", alignItems: "center", justifyContent: "center", gap: 14 }}>
            <button
              type="button"
              onClick={() => setShuffle((s) => !s)}
              title="Shuffle"
              style={{
                color: shuffle ? "var(--accent)" : "var(--text-secondary)",
                padding: 4,
              }}
            >
              <Shuffle size={15} />
            </button>

            <button
              type="button"
              onClick={prevTrack}
              disabled={!currentTrack}
              title="Previous"
              style={{ color: "var(--text-primary)", padding: 4, opacity: currentTrack ? 1 : 0.4 }}
            >
              <SkipBack size={18} fill="currentColor" />
            </button>

            <button
              type="button"
              onClick={togglePlayPause}
              disabled={!currentTrack}
              title={isPlaying ? "Pause" : "Play"}
              className="liquid-pill liquid-pill-active"
              style={{
                width: 38,
                height: 38,
                display: "grid",
                placeItems: "center",
                opacity: currentTrack ? 1 : 0.5,
              }}
            >
              {isBuffering ? (
                <div className="spinner" style={{ borderTopColor: "#fff" }} />
              ) : isPlaying ? (
                <Pause size={17} fill="currentColor" />
              ) : (
                <Play size={17} fill="currentColor" style={{ marginLeft: 2 }} />
              )}
            </button>

            <button
              type="button"
              onClick={nextTrack}
              disabled={!currentTrack}
              title="Next"
              style={{ color: "var(--text-primary)", padding: 4, opacity: currentTrack ? 1 : 0.4 }}
            >
              <SkipForward size={18} fill="currentColor" />
            </button>

            <button
              type="button"
              onClick={cycleRepeat}
              title={`Repeat: ${repeat}`}
              style={{
                color: repeat !== "off" ? "var(--accent)" : "var(--text-secondary)",
                padding: 4,
              }}
            >
              {repeat === "one" ? <Repeat1 size={15} /> : <Repeat size={15} />}
            </button>
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <span className="tabular" style={{ fontSize: 11, color: "var(--text-tertiary)", minWidth: 34, textAlign: "right" }}>
              {formatTime(currentTime)}
            </span>
            <input
              type="range"
              min={0}
              max={effectiveDuration || 100}
              step={0.5}
              value={Math.min(currentTime, effectiveDuration || 100)}
              disabled={!currentTrack}
              onChange={(e) => seekTo(Number(e.target.value))}
              className="scrubber-range"
              style={{
                background: `linear-gradient(to right, var(--accent) ${pct}%, rgba(155,160,180,0.28) ${pct}%)`,
              }}
            />
            <span className="tabular" style={{ fontSize: 11, color: "var(--text-tertiary)", minWidth: 34 }}>
              {formatTime(effectiveDuration)}
            </span>
          </div>
        </div>

        {/* Right: Lyrics, Queue, Volume, Expand */}
        <div
          className="floating-player-extra"
          style={{ display: "flex", alignItems: "center", justifyContent: "flex-end", gap: 8, flexShrink: 0 }}
        >
          <span
            style={{
              fontSize: 10.5,
              padding: "3px 8px",
              borderRadius: 999,
              background: "rgba(255,255,255,0.08)",
              color: "var(--text-secondary)",
              fontWeight: 600,
            }}
            title="Active audio playback engine"
          >
            {engine === "embed" ? "Embed" : "Stream"}
          </span>

          <button
            type="button"
            onClick={() => onOpenOverlay("lyrics")}
            disabled={!currentTrack}
            title="Lyrics"
            style={{ padding: 6, color: "var(--text-secondary)", opacity: currentTrack ? 1 : 0.4 }}
          >
            <Mic2 size={16} />
          </button>

          <button
            type="button"
            onClick={() => onOpenOverlay("queue")}
            disabled={!currentTrack}
            title="Up Next Queue"
            style={{ padding: 6, color: "var(--text-secondary)", opacity: currentTrack ? 1 : 0.4 }}
          >
            <ListMusic size={16} />
          </button>

          <div style={{ display: "flex", alignItems: "center", gap: 6, width: 78 }}>
            <button
              type="button"
              onClick={toggleMute}
              title={muted ? "Unmute" : "Mute"}
              style={{ color: "var(--text-secondary)", display: "grid", placeItems: "center" }}
            >
              {muted || volume === 0 ? <VolumeX size={16} /> : <Volume2 size={16} />}
            </button>
            <input
              type="range"
              min={0}
              max={1}
              step={0.02}
              value={muted ? 0 : volume}
              onChange={(e) => setVolume(Number(e.target.value))}
              className="scrubber-range"
              style={{
                background: `linear-gradient(to right, rgba(255,255,255,0.85) ${(muted ? 0 : volume) * 100}%, rgba(155,160,180,0.28) ${(muted ? 0 : volume) * 100}%)`,
              }}
            />
          </div>

          <button
            type="button"
            onClick={() => onOpenOverlay("lyrics")}
            disabled={!currentTrack}
            title="Expand Now Playing"
            className="liquid-pill"
            style={{
              width: 32,
              height: 32,
              display: "grid",
              placeItems: "center",
              opacity: currentTrack ? 1 : 0.4,
            }}
          >
            <Maximize2 size={14} />
          </button>
        </div>
      </div>
    </div>
  );
}
