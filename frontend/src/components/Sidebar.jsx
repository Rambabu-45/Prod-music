import React from "react";
import {
  Clock,
  Compass,
  Heart,
  Home,
  ListMusic,
  Music2,
  Plus,
  Radio,
  Search,
  Sparkles,
  UserCheck,
  UserPlus,
} from "lucide-react";

export default function Sidebar({
  activeTab,
  onNavigate,
  authStatus,
  localPlaylists,
  ytmPlaylists,
  onOpenAuth,
  onCreatePlaylist,
  onOpenLocalPlaylist,
  onOpenYtmPlaylist,
  engine,
}) {
  const navItems = [
    { id: "home", label: "Listen Now", icon: Home },
    { id: "browse", label: "Browse & Charts", icon: Compass },
    { id: "radio", label: "Moods & Radio", icon: Radio },
    { id: "search", label: "Search", icon: Search },
  ];

  const libraryItems = [
    { id: "library", label: "Library", icon: Music2 },
    { id: "favorites", label: "Favorites", icon: Heart },
    { id: "recents", label: "Recently Played", icon: Clock },
  ];

  return (
    <aside className="sidebar liquid-glass">
      <div className="brand-row">
        <div className="brand-icon">
          <Sparkles size={18} />
        </div>
        <div>
          <div className="brand-title">GlassMusic</div>
          <div className="brand-sub">ytmusicapi · Liquid Glass</div>
        </div>
      </div>

      <div className="sidebar-scroll">
        <div>
          <div className="nav-section-label">Apple Music Flow</div>
          <div className="nav-list">
            {navItems.map((item) => {
              const Icon = item.icon;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={`nav-item ${activeTab === item.id ? "active" : ""}`}
                  onClick={() => onNavigate(item.id)}
                >
                  <Icon size={17} />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        <div>
          <div className="nav-section-label">Library</div>
          <div className="nav-list">
            {libraryItems.map((item) => {
              const Icon = item.icon;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={`nav-item ${activeTab === item.id ? "active" : ""}`}
                  onClick={() => onNavigate(item.id)}
                >
                  <Icon size={17} />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </div>
        </div>

        <div>
          <div className="nav-section-label">
            <span>Playlists</span>
            <button
              type="button"
              onClick={onCreatePlaylist}
              title="Create Playlist"
              style={{
                width: 22,
                height: 22,
                borderRadius: 999,
                display: "grid",
                placeItems: "center",
                background: "rgba(255,255,255,0.1)",
                color: "var(--text-primary)",
              }}
            >
              <Plus size={13} />
            </button>
          </div>

          <div className="nav-list">
            {localPlaylists.map((pl) => (
              <button
                key={pl.id}
                type="button"
                className="nav-item"
                onClick={() => onOpenLocalPlaylist(pl.id)}
              >
                <ListMusic size={16} />
                <span style={{ overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                  {pl.title}
                </span>
              </button>
            ))}

            {ytmPlaylists.map((pl) => (
              <button
                key={pl.playlistId || pl.browseId}
                type="button"
                className="nav-item"
                onClick={() => onOpenYtmPlaylist(pl.playlistId || pl.browseId)}
              >
                <ListMusic size={16} />
                <span style={{ overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                  {pl.title}
                </span>
              </button>
            ))}

            {localPlaylists.length === 0 && ytmPlaylists.length === 0 && (
              <div style={{ fontSize: 12, color: "var(--text-tertiary)", padding: "4px 10px" }}>
                Click + to make a playlist
              </div>
            )}
          </div>
        </div>
      </div>

      <div
        style={{
          padding: 10,
          borderRadius: 18,
          background: "rgba(255,255,255,0.06)",
          border: "1px solid var(--glass-border)",
          display: "flex",
          flexDirection: "column",
          gap: 8,
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            fontSize: 11.5,
            color: "var(--text-secondary)",
          }}
        >
          <span>Playback Engine</span>
          <span
            style={{
              padding: "2px 8px",
              borderRadius: 999,
              background:
                engine === "embed" ? "rgba(245, 158, 11, 0.22)" : "rgba(52, 211, 153, 0.18)",
              color: engine === "embed" ? "#fbbf24" : "#34d399",
              fontWeight: 600,
              fontSize: 10.5,
            }}
          >
            {engine === "embed" ? "YT Embed" : "yt-dlp Stream"}
          </span>
        </div>

        <button
          type="button"
          className="liquid-pill"
          onClick={onOpenAuth}
          style={{
            width: "100%",
            padding: "8px 12px",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            gap: 8,
            fontSize: 12.5,
            fontWeight: 600,
          }}
        >
          {authStatus?.authenticated ? (
            <>
              <UserCheck size={15} style={{ color: "#34d399" }} />
              <span>{authStatus.account?.accountName || "YTM Connected"}</span>
            </>
          ) : (
            <>
              <UserPlus size={15} style={{ color: "var(--accent)" }} />
              <span>Connect YouTube Music</span>
            </>
          )}
        </button>
      </div>
    </aside>
  );
}
