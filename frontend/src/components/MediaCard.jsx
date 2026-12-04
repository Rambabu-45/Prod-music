import React from "react";
import { Disc3, Play, Radio, User } from "lucide-react";
import { formatArtists } from "../api/client";

export default function MediaCard({ item, onOpen, onPlay }) {
  if (!item) return null;
  const isArtist = item.resultType === "artist";
  const isPlayable = Boolean(item.videoId);

  const subtitle = isArtist
    ? [item.rank && `#${item.rank}`, item.subscribers && `${item.subscribers} subscribers`]
        .filter(Boolean)
        .join(" · ") || "Artist"
    : item.artists?.length
    ? formatArtists(item.artists)
    : item.subtitle || item.year || item.resultType || "";

  const handleCardClick = () => {
    if (isPlayable && !item.browseId && !item.playlistId) {
      onPlay?.(item);
    } else {
      onOpen?.(item);
    }
  };

  const handlePlayClick = (e) => {
    e.stopPropagation();
    if (isPlayable) {
      onPlay?.(item);
    } else {
      onOpen?.(item, true);
    }
  };

  return (
    <div
      className="media-card"
      role="button"
      tabIndex={0}
      onClick={handleCardClick}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          handleCardClick();
        }
      }}
    >
      <div className={`media-cover-wrap ${isArtist ? "round" : ""}`}>
        {item.thumbnail ? (
          <img
            className="media-cover"
            src={item.thumbnail}
            alt={item.title}
            loading="lazy"
            referrerPolicy="no-referrer"
          />
        ) : (
          <div
            style={{
              width: "100%",
              height: "100%",
              display: "grid",
              placeItems: "center",
              color: "var(--text-tertiary)",
            }}
          >
            {isArtist ? <User size={38} /> : <Disc3 size={38} />}
          </div>
        )}

        <button
          type="button"
          className="card-play-badge"
          title={isPlayable ? `Play ${item.title}` : `Open ${item.title}`}
          onClick={handlePlayClick}
        >
          {item.resultType === "station" ? (
            <Radio size={17} />
          ) : (
            <Play size={17} fill="currentColor" style={{ marginLeft: 2 }} />
          )}
        </button>
      </div>

      <div>
        <div className="media-card-title">{item.title}</div>
        <div className="media-card-sub">{subtitle}</div>
      </div>
    </div>
  );
}
