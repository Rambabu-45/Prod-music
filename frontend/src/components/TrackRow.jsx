import React from "react";
import { FolderPlus, Heart, ListPlus, Pause, Play, Radio } from "lucide-react";
import { formatArtists, formatTime } from "../api/client";

export default function TrackRow({
  track,
  index,
  isCurrent,
  isPlaying,
  isFavorite,
  onPlay,
  onToggleFavorite,
  onAddToQueue,
  onAddToPlaylist,
  onStartRadio,
  onOpenAlbum,
  onOpenArtist,
}) {
  if (!track) return null;
  const durationLabel =
    track.duration || (track.durationSeconds ? formatTime(track.durationSeconds) : "--:--");

  const primaryArtist = track.artists?.[0];

  return (
    <div
      className={`track-row ${isCurrent ? "playing" : ""}`}
      onDoubleClick={() => track.videoId && onPlay?.(track)}
    >
      <button
        type="button"
        onClick={() => track.videoId && onPlay?.(track)}
        title={isCurrent && isPlaying ? "Pause" : "Play"}
        style={{
          width: 30,
          height: 30,
          borderRadius: 10,
          display: "grid",
          placeItems: "center",
          color: isCurrent ? "var(--accent)" : "var(--text-secondary)",
          fontSize: 13,
          fontWeight: 600,
        }}
        className="tabular"
      >
        {isCurrent && isPlaying ? (
          <Pause size={15} fill="currentColor" />
        ) : isCurrent ? (
          <Play size={15} fill="currentColor" />
        ) : (
          <span>{index + 1}</span>
        )}
      </button>

      {track.thumbnail ? (
        <img
          src={track.thumbnail}
          alt={track.title}
          className="track-thumb"
          loading="lazy"
          referrerPolicy="no-referrer"
        />
      ) : (
        <div
          className="track-thumb"
          style={{
            background: "rgba(255,255,255,0.08)",
            display: "grid",
            placeItems: "center",
            fontSize: 11,
            color: "var(--text-tertiary)",
          }}
        >
          ♪
        </div>
      )}

      <div style={{ minWidth: 0 }}>
        <div
          style={{
            fontSize: 14.5,
            fontWeight: 600,
            color: isCurrent ? "var(--accent)" : "var(--text-primary)",
            whiteSpace: "nowrap",
            overflow: "hidden",
            textOverflow: "ellipsis",
            display: "flex",
            alignItems: "center",
            gap: 6,
          }}
        >
          <span
            style={{ overflow: "hidden", textOverflow: "ellipsis", cursor: "pointer" }}
            onClick={() => track.videoId && onPlay?.(track)}
          >
            {track.title}
          </span>
          {track.isExplicit && (
            <span
              style={{
                fontSize: 10,
                padding: "1px 5px",
                borderRadius: 5,
                background: "rgba(255,255,255,0.14)",
                color: "var(--text-secondary)",
                fontWeight: 700,
                flexShrink: 0,
              }}
            >
              E
            </span>
          )}
        </div>

        <div
          style={{
            fontSize: 12.5,
            color: "var(--text-secondary)",
            whiteSpace: "nowrap",
            overflow: "hidden",
            textOverflow: "ellipsis",
            marginTop: 2,
          }}
        >
          {primaryArtist?.id && onOpenArtist ? (
            <button
              type="button"
              onClick={() => onOpenArtist(primaryArtist.id)}
              style={{ color: "inherit", textAlign: "left" }}
            >
              {formatArtists(track.artists, track.subtitle)}
            </button>
          ) : (
            formatArtists(track.artists, track.subtitle)
          )}
        </div>
      </div>

      <div
        style={{
          fontSize: 12.5,
          color: "var(--text-tertiary)",
          whiteSpace: "nowrap",
          overflow: "hidden",
          textOverflow: "ellipsis",
        }}
      >
        {track.album?.name ? (
          track.album.id && onOpenAlbum ? (
            <button
              type="button"
              onClick={() => onOpenAlbum(track.album.id)}
              style={{ color: "inherit", textAlign: "left" }}
            >
              {track.album.name}
            </button>
          ) : (
            track.album.name
          )
        ) : (
          track.views || ""
        )}
      </div>

      <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
        {track.videoId && onToggleFavorite && (
          <button
            type="button"
            onClick={() => onToggleFavorite(track)}
            title={isFavorite ? "Remove from Favorites" : "Add to Favorites"}
            style={{
              padding: 6,
              borderRadius: 999,
              color: isFavorite ? "var(--accent)" : "var(--text-tertiary)",
            }}
          >
            <Heart size={15} fill={isFavorite ? "currentColor" : "none"} />
          </button>
        )}

        {track.videoId && onAddToQueue && (
          <button
            type="button"
            onClick={() => onAddToQueue(track)}
            title="Add to Up Next"
            style={{ padding: 6, borderRadius: 999, color: "var(--text-tertiary)" }}
          >
            <ListPlus size={15} />
          </button>
        )}

        {track.videoId && onAddToPlaylist && (
          <button
            type="button"
            onClick={() => onAddToPlaylist(track)}
            title="Add to Playlist"
            style={{ padding: 6, borderRadius: 999, color: "var(--text-tertiary)" }}
          >
            <FolderPlus size={15} />
          </button>
        )}

        {track.videoId && onStartRadio && (
          <button
            type="button"
            onClick={() => onStartRadio(track)}
            title="Start Station Radio"
            style={{ padding: 6, borderRadius: 999, color: "var(--text-tertiary)" }}
          >
            <Radio size={15} />
          </button>
        )}

        <span
          className="tabular"
          style={{
            fontSize: 12.5,
            color: "var(--text-tertiary)",
            minWidth: 42,
            textAlign: "right",
          }}
        >
          {durationLabel}
        </span>
      </div>
    </div>
  );
}
