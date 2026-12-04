import React from "react";
import { Plus, UserPlus } from "lucide-react";
import MediaCard from "./MediaCard";
import TrackRow from "./TrackRow";

export default function LibraryView({
  mode, // "library" | "favorites" | "recents"
  authStatus,
  ytmLibrary,
  ytmLoading,
  favorites,
  recents,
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
  onOpenAuth,
  onCreatePlaylist,
  onOpenLocalPlaylist,
}) {
  if (mode === "favorites") {
    const merged = authStatus?.authenticated && ytmLibrary?.liked?.length
      ? ytmLibrary.liked
      : favorites;

    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
        <div className="section-header">
          <div>
            <h1 className="section-title" style={{ fontSize: 28 }}>
              Favorites
            </h1>
            <p className="section-sub">
              {authStatus?.authenticated
                ? "Synced with your YouTube Music Liked Songs"
                : "Saved locally in your browser (connect YouTube Music to sync)"}
            </p>
          </div>
        </div>

        {merged.length === 0 ? (
          <div className="liquid-glass" style={{ borderRadius: 22, padding: 24, color: "var(--text-secondary)" }}>
            Tap the heart icon on any track to save it to Favorites.
          </div>
        ) : (
          <div className="liquid-glass" style={{ borderRadius: 22, padding: 10 }}>
            <div className="track-list">
              {merged.map((track, idx) => (
                <TrackRow
                  key={`${track.videoId || idx}`}
                  track={track}
                  index={idx}
                  isCurrent={currentTrack?.videoId === track.videoId}
                  isPlaying={isPlaying}
                  isFavorite={isFavoriteFn(track.videoId)}
                  onPlay={(t) => onPlayTrack(t, merged)}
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
        )}
      </div>
    );
  }

  if (mode === "recents") {
    const tracks = recents.length
      ? recents
      : ytmLibrary?.history || [];

    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 20 }}>
        <h1 className="section-title" style={{ fontSize: 28 }}>
          Recently Played
        </h1>
        {tracks.length === 0 ? (
          <div className="liquid-glass" style={{ borderRadius: 22, padding: 24, color: "var(--text-secondary)" }}>
            Tracks you play will show up here.
          </div>
        ) : (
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
        )}
      </div>
    );
  }

  // Full Library overview
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 28 }}>
      <div className="section-header">
        <div>
          <h1 className="section-title" style={{ fontSize: 28 }}>
            Your Library
          </h1>
          <p className="section-sub">
            {authStatus?.authenticated
              ? `Signed in as ${authStatus.account?.accountName || "YouTube Music User"}`
              : "Using local browser library. Connect YouTube Music for cloud playlists, albums & liked tracks."}
          </p>
        </div>

        <div style={{ display: "flex", gap: 10 }}>
          <button
            type="button"
            className="liquid-pill"
            onClick={onCreatePlaylist}
            style={{
              padding: "8px 16px",
              display: "flex",
              alignItems: "center",
              gap: 7,
              fontSize: 13.5,
              fontWeight: 600,
            }}
          >
            <Plus size={15} />
            <span>New Playlist</span>
          </button>

          {!authStatus?.authenticated && (
            <button
              type="button"
              className="liquid-pill liquid-pill-active"
              onClick={onOpenAuth}
              style={{
                padding: "8px 16px",
                display: "flex",
                alignItems: "center",
                gap: 7,
                fontSize: 13.5,
                fontWeight: 700,
              }}
            >
              <UserPlus size={15} />
              <span>Connect YTM</span>
            </button>
          )}
        </div>
      </div>

      {ytmLoading && (
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <div className="spinner" />
          <span style={{ fontSize: 14, color: "var(--text-secondary)" }}>
            Syncing your YouTube Music library…
          </span>
        </div>
      )}

      {localPlaylists.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Local Playlists</h2>
          </div>
          <div className="media-grid">
            {localPlaylists.map((pl) => (
              <MediaCard
                key={pl.id}
                item={{
                  resultType: "playlist",
                  title: pl.title,
                  subtitle: `${pl.tracks?.length || 0} songs`,
                  thumbnail: pl.tracks?.[0]?.thumbnail || null,
                }}
                onOpen={() => onOpenLocalPlaylist(pl.id)}
              />
            ))}
          </div>
        </section>
      )}

      {ytmLibrary?.playlists?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">YouTube Music Playlists</h2>
          </div>
          <div className="media-grid">
            {ytmLibrary.playlists.map((pl, idx) => (
              <MediaCard
                key={`${pl.playlistId || idx}`}
                item={pl}
                onOpen={onOpenItem}
              />
            ))}
          </div>
        </section>
      )}

      {ytmLibrary?.albums?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Saved Albums</h2>
          </div>
          <div className="media-grid">
            {ytmLibrary.albums.map((alb, idx) => (
              <MediaCard
                key={`${alb.browseId || idx}`}
                item={{ ...alb, resultType: "album" }}
                onOpen={onOpenItem}
              />
            ))}
          </div>
        </section>
      )}

      {ytmLibrary?.artists?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Subscribed Artists</h2>
          </div>
          <div className="media-grid">
            {ytmLibrary.artists.map((art, idx) => (
              <MediaCard
                key={`${art.browseId || idx}`}
                item={{ ...art, resultType: "artist" }}
                onOpen={onOpenItem}
              />
            ))}
          </div>
        </section>
      )}

      {ytmLibrary?.songs?.length > 0 && (
        <section>
          <div className="section-header">
            <h2 className="section-title">Library Songs</h2>
          </div>
          <div className="liquid-glass" style={{ borderRadius: 22, padding: 10 }}>
            <div className="track-list">
              {ytmLibrary.songs.map((track, idx) => (
                <TrackRow
                  key={`${track.videoId || idx}`}
                  track={track}
                  index={idx}
                  isCurrent={currentTrack?.videoId === track.videoId}
                  isPlaying={isPlaying}
                  isFavorite={isFavoriteFn(track.videoId)}
                  onPlay={(t) => onPlayTrack(t, ytmLibrary.songs)}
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
    </div>
  );
}
