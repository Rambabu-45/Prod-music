import React, { useState } from "react";
import { ListPlus, X } from "lucide-react";

export default function PlaylistModal({ open, onClose, authStatus, onCreate }) {
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [saveToYtm, setSaveToYtm] = useState(Boolean(authStatus?.authenticated));
  const [loading, setLoading] = useState(false);

  if (!open) return null;

  const submit = async (e) => {
    e.preventDefault();
    if (!title.trim()) return;
    setLoading(true);
    try {
      await onCreate({
        title: title.trim(),
        description: description.trim(),
        cloud: Boolean(authStatus?.authenticated && saveToYtm),
      });
      setTitle("");
      setDescription("");
      onClose();
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card liquid-glass-elevated" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <ListPlus size={20} style={{ color: "var(--accent)" }} />
            <h2 style={{ fontSize: 18, fontWeight: 700 }}>New Playlist</h2>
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

        <form onSubmit={submit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Playlist name"
            autoFocus
            style={{
              borderRadius: 14,
              padding: "10px 14px",
              background: "rgba(255,255,255,0.08)",
              border: "1px solid var(--glass-border)",
              outline: "none",
              fontSize: 14,
            }}
          />
          <textarea
            rows={3}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Description (optional)"
            style={{
              borderRadius: 14,
              padding: "10px 14px",
              background: "rgba(255,255,255,0.08)",
              border: "1px solid var(--glass-border)",
              outline: "none",
              fontSize: 13.5,
            }}
          />

          {authStatus?.authenticated && (
            <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
              <input
                type="checkbox"
                checked={saveToYtm}
                onChange={(e) => setSaveToYtm(e.target.checked)}
              />
              <span>Create directly on my YouTube Music account</span>
            </label>
          )}

          <button
            type="submit"
            disabled={loading || !title.trim()}
            className="liquid-pill liquid-pill-active"
            style={{ padding: "10px 18px", fontWeight: 700 }}
          >
            {loading ? "Creating…" : "Create Playlist"}
          </button>
        </form>
      </div>
    </div>
  );
}
