import React from "react";
import { FolderPlus, Plus, X } from "lucide-react";

export default function AddToPlaylistModal({
  track,
  onClose,
  localPlaylists,
  ytmPlaylists,
  onSelectLocal,
  onSelectYtm,
  onOpenCreate,
}) {
  if (!track) return null;

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card liquid-glass-elevated" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <FolderPlus size={20} style={{ color: "var(--accent)" }} />
            <h2 style={{ fontSize: 18, fontWeight: 700 }}>Add to Playlist</h2>
          </div>
          <button
            type="button"
            className="liquid-pill"
            onClick={onClose}
            style={{ width: 32, height: 32, display: "grid", placeItems: "center" }}
          >
            <X size={16} />
          </button>
        </div>

        <div style={{ fontSize: 13.5, color: "var(--text-secondary)" }}>
          Track: <strong>{track.title}</strong>
        </div>

        <div style={{ display: "flex", flexDirection: "column", gap: 8, maxHeight: 280, overflowY: "auto" }}>
          {localPlaylists.map((pl) => (
            <button
              key={pl.id}
              type="button"
              className="liquid-pill"
              onClick={() => {
                onSelectLocal(pl.id, track);
                onClose();
              }}
              style={{
                padding: "10px 14px",
                borderRadius: 14,
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                fontSize: 13.5,
                fontWeight: 600,
              }}
            >
              <span>{pl.title}</span>
              <span style={{ fontSize: 11.5, color: "var(--text-tertiary)" }}>
                Local · {pl.tracks?.length || 0} songs
              </span>
            </button>
          ))}

          {ytmPlaylists.map((pl) => {
            const pid = pl.playlistId || pl.browseId?.replace(/^VL/, "");
            if (!pid) return null;
            return (
              <button
                key={pid}
                type="button"
                className="liquid-pill"
                onClick={async () => {
                  await onSelectYtm(pid, track);
                  onClose();
                }}
                style={{
                  padding: "10px 14px",
                  borderRadius: 14,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  fontSize: 13.5,
                  fontWeight: 600,
                }}
              >
                <span>{pl.title}</span>
                <span style={{ fontSize: 11.5, color: "#34d399" }}>YouTube Music</span>
              </button>
            );
          })}

          {localPlaylists.length === 0 && ytmPlaylists.length === 0 && (
            <div style={{ fontSize: 13, color: "var(--text-tertiary)", padding: "8px 4px" }}>
              No playlists yet. Create one below!
            </div>
          )}
        </div>

        <button
          type="button"
          className="liquid-pill liquid-pill-active"
          onClick={() => {
            onClose();
            onOpenCreate();
          }}
          style={{
            padding: "10px 16px",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            gap: 8,
            fontWeight: 700,
          }}
        >
          <Plus size={16} />
          <span>Create New Playlist</span>
        </button>
      </div>
    </div>
  );
}
