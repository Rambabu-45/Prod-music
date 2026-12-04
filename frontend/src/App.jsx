import React, { useCallback, useEffect, useState } from "react";
import { api, loadLocalStore, saveLocalStore } from "./api/client";
import { useAudioPlayer } from "./hooks/useAudioPlayer";
import AddToPlaylistModal from "./components/AddToPlaylistModal";
import AuthModal from "./components/AuthModal";
import DetailView from "./components/DetailView";
import FloatingPlayer from "./components/FloatingPlayer";
import HomeView from "./components/HomeView";
import LibraryView from "./components/LibraryView";
import NowPlayingOverlay from "./components/NowPlayingOverlay";
import PlaylistModal from "./components/PlaylistModal";
import SearchView from "./components/SearchView";
import Sidebar from "./components/Sidebar";
import TopBar from "./components/TopBar";

export default function App() {
  const [theme, setTheme] = useState("dark");
  const [navState, setNavState] = useState({
    stack: [{ tab: "home", query: "", detail: null }],
    idx: 0,
  });

  const [authStatus, setAuthStatus] = useState({ authenticated: false, mode: "guest" });
  const [ytmLibrary, setYtmLibrary] = useState(null);
  const [ytmLoading, setYtmLoading] = useState(false);

  const [localStore, setLocalStore] = useState(() => loadLocalStore());
  const [overlayState, setOverlayState] = useState({ open: false, tab: "lyrics" });
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [playlistModalOpen, setPlaylistModalOpen] = useState(false);
  const [playlistTargetTrack, setPlaylistTargetTrack] = useState(null);
  const [embedCollapsed, setEmbedCollapsed] = useState(false);

  const currentRoute = navState.stack[navState.idx] || { tab: "home", query: "", detail: null };

  useEffect(() => {
    document.documentElement.setAttribute("data-theme", theme);
  }, [theme]);

  useEffect(() => {
    saveLocalStore(localStore);
  }, [localStore]);

  const loadYtmLibrary = useCallback(async () => {
    setYtmLoading(true);
    try {
      const lib = await api.getLibrary();
      setYtmLibrary(lib);
    } catch {
      setYtmLibrary(null);
    } finally {
      setYtmLoading(false);
    }
  }, []);

  useEffect(() => {
    api
      .authStatus()
      .then((status) => {
        setAuthStatus(status);
        if (status.authenticated) {
          loadYtmLibrary();
        }
      })
      .catch(() => {});
  }, [loadYtmLibrary]);

  const pushRoute = useCallback((nextRoute) => {
    setNavState((prev) => {
      const sliced = prev.stack.slice(0, prev.idx + 1);
      return { stack: [...sliced, nextRoute], idx: sliced.length };
    });
  }, []);

  const navigateTab = useCallback(
    (tab) => {
      pushRoute({ tab, query: currentRoute.query || "", detail: null });
    },
    [currentRoute.query, pushRoute]
  );

  const handleSearchSubmit = useCallback(
    (q) => {
      pushRoute({ tab: "search", query: q, detail: null });
    },
    [pushRoute]
  );

  const openAlbum = useCallback(
    (browseId, autoPlay = false) => {
      if (!browseId) return;
      pushRoute({
        tab: "detail",
        query: currentRoute.query || "",
        detail: { type: "album", id: browseId, autoPlay },
      });
    },
    [currentRoute.query, pushRoute]
  );

  const openArtist = useCallback(
    (channelId) => {
      if (!channelId) return;
      pushRoute({
        tab: "detail",
        query: currentRoute.query || "",
        detail: { type: "artist", id: channelId },
      });
    },
    [currentRoute.query, pushRoute]
  );

  const openPlaylist = useCallback(
    (playlistId, autoPlay = false) => {
      if (!playlistId) return;
      pushRoute({
        tab: "detail",
        query: currentRoute.query || "",
        detail: { type: "playlist", id: playlistId, autoPlay },
      });
    },
    [currentRoute.query, pushRoute]
  );

  const openLocalPlaylist = useCallback(
    (id) => {
      pushRoute({
        tab: "detail",
        query: currentRoute.query || "",
        detail: { type: "localPlaylist", id },
      });
    },
    [currentRoute.query, pushRoute]
  );

  const handleOpenItem = useCallback(
    (item, autoPlay = false) => {
      if (!item) return;
      if (item.resultType === "artist" && item.browseId) {
        openArtist(item.browseId);
      } else if (item.resultType === "album" && item.browseId) {
        openAlbum(item.browseId, autoPlay);
      } else if (item.playlistId) {
        openPlaylist(item.playlistId, autoPlay);
      } else if (item.browseId) {
        const id = item.browseId;
        if (String(id).startsWith("UC")) openArtist(id);
        else if (String(id).startsWith("MPRE")) openAlbum(id, autoPlay);
        else openPlaylist(id.replace(/^VL/, ""), autoPlay);
      }
    },
    [openAlbum, openArtist, openPlaylist]
  );

  const handleTrackPlayed = useCallback((track) => {
    if (!track?.videoId) return;
    setLocalStore((prev) => {
      const filtered = prev.recents.filter((t) => t.videoId !== track.videoId);
      return {
        ...prev,
        recents: [track, ...filtered].slice(0, 40),
      };
    });
  }, []);

  const player = useAudioPlayer({ onTrackPlayed: handleTrackPlayed });

  // Spacebar play/pause shortcut outside form inputs
  useEffect(() => {
    const onKeyDown = (e) => {
      if (
        e.code === "Space" &&
        !["INPUT", "TEXTAREA", "SELECT"].includes(document.activeElement?.tagName)
      ) {
        if (player.currentTrack) {
          e.preventDefault();
          player.togglePlayPause();
        }
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [player]);

  const isFavoriteFn = useCallback(
    (videoId) => {
      if (!videoId) return false;
      if (authStatus.authenticated && ytmLibrary?.liked?.some((t) => t.videoId === videoId)) {
        return true;
      }
      return localStore.favorites.some((t) => t.videoId === videoId);
    },
    [authStatus.authenticated, localStore.favorites, ytmLibrary?.liked]
  );

  const toggleFavorite = useCallback(
    async (track) => {
      if (!track?.videoId) return;
      const currentlyFav = isFavoriteFn(track.videoId);

      setLocalStore((prev) => {
        const exists = prev.favorites.some((t) => t.videoId === track.videoId);
        return {
          ...prev,
          favorites: exists
            ? prev.favorites.filter((t) => t.videoId !== track.videoId)
            : [track, ...prev.favorites],
        };
      });

      if (authStatus.authenticated) {
        try {
          await api.rateSong(track.videoId, currentlyFav ? "INDIFFERENT" : "LIKE");
          loadYtmLibrary();
        } catch {
          // keep optimistic local state
        }
      }
    },
    [authStatus.authenticated, isFavoriteFn, loadYtmLibrary]
  );

  const handleCreatePlaylist = useCallback(
    async ({ title, description, cloud }) => {
      if (cloud && authStatus.authenticated) {
        const res = await api.createPlaylist(title, description);
        await loadYtmLibrary();
        if (res.playlistId) openPlaylist(res.playlistId);
        return;
      }
      const id = `local-${Date.now()}`;
      setLocalStore((prev) => ({
        ...prev,
        playlists: [{ id, title, description, tracks: [] }, ...prev.playlists],
      }));
      openLocalPlaylist(id);
    },
    [authStatus.authenticated, loadYtmLibrary, openLocalPlaylist, openPlaylist]
  );

  const handleAddTrackToLocalPlaylist = useCallback((playlistId, track) => {
    if (!track?.videoId) return;
    setLocalStore((prev) => ({
      ...prev,
      playlists: prev.playlists.map((pl) => {
        if (pl.id !== playlistId) return pl;
        if (pl.tracks.some((t) => t.videoId === track.videoId)) return pl;
        return { ...pl, tracks: [...pl.tracks, track] };
      }),
    }));
  }, []);

  const handleAddTrackToYtmPlaylist = useCallback(
    async (playlistId, track) => {
      if (!track?.videoId || !authStatus.authenticated) return;
      await api.addPlaylistItems(playlistId, [track.videoId]);
      loadYtmLibrary();
    },
    [authStatus.authenticated, loadYtmLibrary]
  );

  const handleAuthUpdated = useCallback(
    (status) => {
      setAuthStatus(status);
      if (status.authenticated) {
        loadYtmLibrary();
      } else {
        setYtmLibrary(null);
      }
    },
    [loadYtmLibrary]
  );

  return (
    <>
      {/* Dynamic Liquid Glass Ambient Chromatic Backdrop */}
      <div className="ambient-canvas" aria-hidden="true">
        <div className="ambient-orb ambient-orb-1" />
        <div className="ambient-orb ambient-orb-2" />
        <div className="ambient-orb ambient-orb-3" />
      </div>

      {/* Persistent YouTube IFrame Embed Container (visible PiP only during embed fallback) */}
      <div
        className="liquid-glass"
        style={{
          position: "fixed",
          right: 26,
          bottom: 110,
          zIndex: player.engine === "embed" && !embedCollapsed ? 45 : -1,
          width: 264,
          borderRadius: 18,
          overflow: "hidden",
          opacity: player.engine === "embed" && !embedCollapsed ? 1 : 0,
          pointerEvents: player.engine === "embed" && !embedCollapsed ? "auto" : "none",
          transition: "opacity 0.25s ease",
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            padding: "5px 10px",
            fontSize: 11,
            color: "var(--text-secondary)",
          }}
        >
          <span>YouTube Embed Fallback</span>
          <button
            type="button"
            onClick={() => setEmbedCollapsed(true)}
            style={{ fontSize: 11, fontWeight: 700 }}
          >
            Hide
          </button>
        </div>
        <div ref={player.embedContainerRef} style={{ width: 264, height: 148 }} />
      </div>

      {player.engine === "embed" && embedCollapsed && (
        <button
          type="button"
          className="liquid-pill"
          onClick={() => setEmbedCollapsed(false)}
          style={{
            position: "fixed",
            right: 26,
            bottom: 110,
            zIndex: 45,
            padding: "6px 12px",
            fontSize: 11.5,
            fontWeight: 600,
          }}
        >
          Show YT Video
        </button>
      )}

      <div className="app-shell">
        <Sidebar
          activeTab={currentRoute.tab}
          onNavigate={navigateTab}
          authStatus={authStatus}
          localPlaylists={localStore.playlists}
          ytmPlaylists={ytmLibrary?.playlists || []}
          onOpenAuth={() => setAuthModalOpen(true)}
          onCreatePlaylist={() => setPlaylistModalOpen(true)}
          onOpenLocalPlaylist={openLocalPlaylist}
          onOpenYtmPlaylist={(pid) => openPlaylist(pid)}
          engine={player.engine}
        />

        <main className="main-stage liquid-glass">
          <TopBar
            canGoBack={navState.idx > 0}
            canGoForward={navState.idx < navState.stack.length - 1}
            onBack={() =>
              setNavState((prev) =>
                prev.idx > 0 ? { ...prev, idx: prev.idx - 1 } : prev
              )
            }
            onForward={() =>
              setNavState((prev) =>
                prev.idx < prev.stack.length - 1 ? { ...prev, idx: prev.idx + 1 } : prev
              )
            }
            searchQuery={currentRoute.query}
            onSearchSubmit={handleSearchSubmit}
            theme={theme}
            onToggleTheme={() => setTheme((t) => (t === "dark" ? "light" : "dark"))}
            authStatus={authStatus}
            onOpenAuth={() => setAuthModalOpen(true)}
          />

          <div className="content-scroll">
            {(currentRoute.tab === "home" ||
              currentRoute.tab === "browse" ||
              currentRoute.tab === "radio") && (
              <HomeView
                mode={currentRoute.tab}
                currentTrack={player.currentTrack}
                isPlaying={player.isPlaying}
                isFavoriteFn={isFavoriteFn}
                onPlayTrack={player.playTrack}
                onOpenItem={handleOpenItem}
                onToggleFavorite={toggleFavorite}
                onAddToQueue={(t) => player.addToQueue(t)}
                onAddToPlaylist={(t) => setPlaylistTargetTrack(t)}
                onStartRadio={player.startRadio}
                onOpenArtist={openArtist}
                onOpenAlbum={openAlbum}
              />
            )}

            {currentRoute.tab === "search" && (
              <SearchView
                query={currentRoute.query}
                currentTrack={player.currentTrack}
                isPlaying={player.isPlaying}
                isFavoriteFn={isFavoriteFn}
                onPlayTrack={player.playTrack}
                onOpenItem={handleOpenItem}
                onToggleFavorite={toggleFavorite}
                onAddToQueue={(t) => player.addToQueue(t)}
                onAddToPlaylist={(t) => setPlaylistTargetTrack(t)}
                onStartRadio={player.startRadio}
                onOpenArtist={openArtist}
                onOpenAlbum={openAlbum}
                onQuickSearch={handleSearchSubmit}
              />
            )}

            {currentRoute.tab === "detail" && (
              <DetailView
                target={currentRoute.detail}
                localPlaylists={localStore.playlists}
                currentTrack={player.currentTrack}
                isPlaying={player.isPlaying}
                isFavoriteFn={isFavoriteFn}
                onPlayTrack={player.playTrack}
                onOpenItem={handleOpenItem}
                onToggleFavorite={toggleFavorite}
                onAddToQueue={(t) => player.addToQueue(t)}
                onAddToPlaylist={(t) => setPlaylistTargetTrack(t)}
                onStartRadio={player.startRadio}
                onOpenArtist={openArtist}
                onOpenAlbum={openAlbum}
              />
            )}

            {(currentRoute.tab === "library" ||
              currentRoute.tab === "favorites" ||
              currentRoute.tab === "recents") && (
              <LibraryView
                mode={currentRoute.tab}
                authStatus={authStatus}
                ytmLibrary={ytmLibrary}
                ytmLoading={ytmLoading}
                favorites={localStore.favorites}
                recents={localStore.recents}
                localPlaylists={localStore.playlists}
                currentTrack={player.currentTrack}
                isPlaying={player.isPlaying}
                isFavoriteFn={isFavoriteFn}
                onPlayTrack={player.playTrack}
                onOpenItem={handleOpenItem}
                onToggleFavorite={toggleFavorite}
                onAddToQueue={(t) => player.addToQueue(t)}
                onAddToPlaylist={(t) => setPlaylistTargetTrack(t)}
                onStartRadio={player.startRadio}
                onOpenArtist={openArtist}
                onOpenAlbum={openAlbum}
                onOpenAuth={() => setAuthModalOpen(true)}
                onCreatePlaylist={() => setPlaylistModalOpen(true)}
                onOpenLocalPlaylist={openLocalPlaylist}
              />
            )}
          </div>
        </main>
      </div>

      <FloatingPlayer
        player={player}
        isFavorite={isFavoriteFn(player.currentTrack?.videoId)}
        onToggleFavorite={toggleFavorite}
        onOpenAlbum={openAlbum}
        onOpenArtist={openArtist}
        onOpenOverlay={(tab) => setOverlayState({ open: true, tab })}
      />

      <NowPlayingOverlay
        open={overlayState.open}
        initialTab={overlayState.tab}
        onClose={() => setOverlayState((prev) => ({ ...prev, open: false }))}
        player={player}
        isFavorite={isFavoriteFn(player.currentTrack?.videoId)}
        onToggleFavorite={toggleFavorite}
      />

      <AuthModal
        open={authModalOpen}
        onClose={() => setAuthModalOpen(false)}
        authStatus={authStatus}
        onAuthUpdated={handleAuthUpdated}
      />

      <PlaylistModal
        open={playlistModalOpen}
        onClose={() => setPlaylistModalOpen(false)}
        authStatus={authStatus}
        onCreate={handleCreatePlaylist}
      />

      <AddToPlaylistModal
        track={playlistTargetTrack}
        onClose={() => setPlaylistTargetTrack(null)}
        localPlaylists={localStore.playlists}
        ytmPlaylists={ytmLibrary?.playlists || []}
        onSelectLocal={handleAddTrackToLocalPlaylist}
        onSelectYtm={handleAddTrackToYtmPlaylist}
        onOpenCreate={() => setPlaylistModalOpen(true)}
      />
    </>
  );
}
