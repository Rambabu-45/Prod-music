import React, { useEffect, useRef, useState } from "react";
import {
  ChevronDown,
  Heart,
  ListMusic,
  Mic2,
  Pause,
  Play,
  Radio,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
} from "lucide-react";
import { api, formatArtists, formatTime } from "../api/client";

export default function NowPlayingOverlay({
  open,
  initialTab,
  onClose,
  player,
  isFavorite,
  onToggleFavorite,
}) {
  const [tab, setTab] = useState(initialTab || "lyrics");
  const [lyricsData, setLyricsData] = useState(null);
  const [lyricsLoading, setLyricsLoading] = useState(false);
  const activeLineRef = useRef(null);

  const {
    currentTrack,
    queue,
    queueIndex,
    isPlaying,
    isBuffering,
    currentTime,
    duration,
    shuffle,
    repeat,
    engine,
    preferredEngine,
    togglePlayPause,
    nextTrack,
    prevTrack,
    seekTo,
    playFromQueueIndex,
    startRadio,
    setShuffle,
    cycleRepeat,
    switchEngineForCurrent,
  } = player;

  useEffect(() => {
    if (initialTab) setTab(initialTab);
  }, [initialTab, open]);

  useEffect(() => {
    if (!open || !currentTrack?.videoId) return;
    let cancelled = false;
    setLyricsLoading(true);
    api
      .getLyrics(currentTrack.videoId, {
        title: currentTrack.title,
        artist: formatArtists(currentTrack.artists, currentTrack.subtitle),
        durationSeconds: currentTrack.durationSeconds,
      })
      .then((res) => {
        if (!cancelled) setLyricsData(res);
      })
      .catch(() => {
        if (!cancelled) {
          setLyricsData({ available: false, hasTimestamps: false, lines: [], text: null });
        }
      })
      .finally(() => {
        if (!cancelled) setLyricsLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [open, currentTrack?.videoId]);

  const currentMs = currentTime * 1000;
  let activeLineIndex = -1;
  if (lyricsData?.hasTimestamps && lyricsData.lines?.length) {
    for (let i = 0; i < lyricsData.lines.length; i += 1) {
      const line = lyricsData.lines[i];
      if (line.startTimeMs != null && currentMs >= line.startTimeMs) {
        activeLineIndex = i;
      }
    }
  }

  useEffect(() => {
    if (activeLineRef.current) {
      activeLineRef.current.scrollIntoView({ behavior: "smooth", block: "center" });
    }
  }, [activeLineIndex]);

  if (!open || !currentTrack) return null;

  const effectiveDuration = duration || currentTrack.durationSeconds || 0;
  const pct =
    effectiveDuration > 0 ? Math.min(100, (currentTime / effectiveDuration) * 100) : 0;

  return (
    <div className="now-playing-overlay">
      {currentTrack.thumbnail && (
        <div
          className="now-playing-backdrop"
          style={{ backgroundImage: `url(${currentTrack.thumbnail})` }}
        />
      )}

      {/* Header bar */}
      <div
        style={{
          position: "relative",
          zIndex: 1,
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          padding: "18px 34px 0",
        }}
      >
        <button
          type="button"
          className="liquid-pill"
          onClick={onClose}
          style={{
            padding: "8px 14px",
            display: "flex",
            alignItems: "center",
            gap: 6,
            fontSize: 13.5,
            fontWeight: 600,
          }}
        >
          <ChevronDown size={17} />
          <span>Minimize</span>
        </button>

        <div className="chip-row">
          <button
            type="button"
            className={`liquid-pill ${tab === "lyrics" ? "liquid-pill-active" : ""}`}
            onClick={() => setTab("lyrics")}
            style={{
              padding: "8px 16px",
              display: "flex",
              alignItems: "center",
              gap: 7,
              fontSize: 13.5,
              fontWeight: 600,
            }}
          >
            <Mic2 size={15} />
            <span>Lyrics</span>
          </button>

          <button
            type="button"
            className={`liquid-pill ${tab === "queue" ? "liquid-pill-active" : ""}`}
            onClick={() => setTab("queue")}
            style={{
              padding: "8px 16px",
              display: "flex",
              alignItems: "center",
              gap: 7,
              fontSize: 13.5,
              fontWeight: 600,
            }}
          >
            <ListMusic size={15} />
            <span>Up Next ({queue.length})</span>
          </button>
        </div>

        <button
          type="button"
          className="liquid-pill"
          onClick={() =>
            switchEngineForCurrent(engine === "embed" || preferredEngine === "embed" ? "auto" : "embed")
          }
          style={{ padding: "8px 14px", fontSize: 12.5, fontWeight: 600 }}
          title="Switch between yt-dlp direct audio stream and YouTube Embed fallback"
        >
          Engine: {engine === "embed" ? "YouTube Embed" : "yt-dlp Stream"}
        </button>
      </div>

      {/* Main Split Stage */}
      <div className="now-playing-content">
        {/* Left: Artwork & Transport */}
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            gap: 24,
            minHeight: 0,
          }}
        >
          <div
            style={{
              width: "min(370px, 42vh)",
              height: "min(370px, 42vh)",
              borderRadius: 26,
              overflow: "hidden",
              boxShadow: isPlaying
                ? "0 34px 80px rgba(0,0,0,0.62)"
                : "0 18px 40px rgba(0,0,0,0.4)",
              transform: isPlaying ? "scale(1)" : "scale(0.93)",
              transition: "transform 0.45s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.45s ease",
              background: "rgba(255,255,255,0.08)",
            }}
          >
            {currentTrack.thumbnail && (
              <img
                src={currentTrack.thumbnail}
                alt={currentTrack.title}
                referrerPolicy="no-referrer"
                style={{ width: "100%", height: "100%", objectFit: "cover" }}
              />
            )}
          </div>

          <div style={{ width: "100%", maxWidth: 420, display: "flex", flexDirection: "column", gap: 16 }}>
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 12 }}>
              <div style={{ minWidth: 0 }}>
                <div
                  style={{
                    fontSize: 22,
                    fontWeight: 800,
                    letterSpacing: "-0.02em",
                    whiteSpace: "nowrap",
                    overflow: "hidden",
                    textOverflow: "ellipsis",
                  }}
                >
                  {currentTrack.title}
                </div>
                <div style={{ fontSize: 15, color: "rgba(255,255,255,0.72)", marginTop: 2 }}>
                  {formatArtists(currentTrack.artists, currentTrack.subtitle)}
                </div>
              </div>

              <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                <button
                  type="button"
                  className="liquid-pill"
                  onClick={() => startRadio(currentTrack)}
                  title="Start Radio"
                  style={{ width: 38, height: 38, display: "grid", placeItems: "center" }}
                >
                  <Radio size={16} />
                </button>
                <button
                  type="button"
                  className="liquid-pill"
                  onClick={() => onToggleFavorite(currentTrack)}
                  title="Favorite"
                  style={{
                    width: 38,
                    height: 38,
                    display: "grid",
                    placeItems: "center",
                    color: isFavorite ? "#fa2d48" : "#fff",
                  }}
                >
                  <Heart size={17} fill={isFavorite ? "currentColor" : "none"} />
                </button>
              </div>
            </div>

            <div>
              <input
                type="range"
                min={0}
                max={effectiveDuration || 100}
                step={0.5}
                value={Math.min(currentTime, effectiveDuration || 100)}
                onChange={(e) => seekTo(Number(e.target.value))}
                className="scrubber-range"
                style={{
                  background: `linear-gradient(to right, rgba(255,255,255,0.92) ${pct}%, rgba(255,255,255,0.22) ${pct}%)`,
                }}
              />
              <div
                className="tabular"
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  fontSize: 12,
                  color: "rgba(255,255,255,0.6)",
                  marginTop: 6,
                }}
              >
                <span>{formatTime(currentTime)}</span>
                <span>{formatTime(effectiveDuration)}</span>
              </div>
            </div>

            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", padding: "0 12px" }}>
              <button
                type="button"
                onClick={() => setShuffle((s) => !s)}
                style={{ color: shuffle ? "#fa2d48" : "rgba(255,255,255,0.7)", padding: 8 }}
              >
                <Shuffle size={19} />
              </button>
              <button type="button" onClick={prevTrack} style={{ padding: 8 }}>
                <SkipBack size={26} fill="currentColor" />
              </button>
              <button
                type="button"
                onClick={togglePlayPause}
                className="liquid-pill"
                style={{
                  width: 64,
                  height: 64,
                  display: "grid",
                  placeItems: "center",
                  background: "rgba(255,255,255,0.18)",
                }}
              >
                {isBuffering ? (
                  <div className="spinner" style={{ width: 24, height: 24, borderTopColor: "#fff" }} />
                ) : isPlaying ? (
                  <Pause size={26} fill="currentColor" />
                ) : (
                  <Play size={26} fill="currentColor" style={{ marginLeft: 3 }} />
                )}
              </button>
              <button type="button" onClick={nextTrack} style={{ padding: 8 }}>
                <SkipForward size={26} fill="currentColor" />
              </button>
              <button
                type="button"
                onClick={cycleRepeat}
                style={{ color: repeat !== "off" ? "#fa2d48" : "rgba(255,255,255,0.7)", padding: 8 }}
              >
                {repeat === "one" ? <Repeat1 size={19} /> : <Repeat size={19} />}
              </button>
            </div>
          </div>
        </div>

        {/* Right: Lyrics or Queue */}
        <div
          className="liquid-glass"
          style={{
            borderRadius: 28,
            padding: 24,
            minHeight: 0,
            overflowY: "auto",
            display: "flex",
            flexDirection: "column",
            gap: 8,
            background: "rgba(255,255,255,0.06)",
          }}
        >
          {tab === "lyrics" ? (
            lyricsLoading ? (
              <div style={{ display: "grid", placeItems: "center", flex: 1 }}>
                <div className="spinner" style={{ width: 26, height: 26 }} />
              </div>
            ) : !lyricsData?.available || !lyricsData.lines?.length ? (
              <div style={{ margin: "auto", textAlign: "center", color: "rgba(255,255,255,0.6)" }}>
                <Mic2 size={32} style={{ marginBottom: 10, opacity: 0.7 }} />
                <div style={{ fontSize: 17, fontWeight: 700, color: "#fff" }}>
                  No lyrics available
                </div>
                <div style={{ fontSize: 13.5, marginTop: 4 }}>
                  YouTube Music did not return lyrics for this track.
                </div>
              </div>
            ) : (
              <>
                {lyricsData.lines.map((line, i) => {
                  const isActive = lyricsData.hasTimestamps && i === activeLineIndex;
                  const canSeek = line.startTimeMs != null;
                  return (
                    <button
                      key={`${i}-${line.startTimeMs ?? "plain"}`}
                      ref={isActive ? activeLineRef : null}
                      type="button"
                      className={`lyric-line ${isActive || !lyricsData.hasTimestamps ? "active" : ""}`}
                      style={{
                        cursor: canSeek ? "pointer" : "default",
                        fontSize: lyricsData.hasTimestamps ? 24 : 18,
                        background:
                          !lyricsData.hasTimestamps ? "transparent" : undefined,
                      }}
                      onClick={() => canSeek && seekTo(line.startTimeMs / 1000)}
                    >
                      {line.text || " "}
                    </button>
                  );
                })}
                {lyricsData.source && (
                  <div style={{ fontSize: 12, color: "rgba(255,255,255,0.45)", marginTop: 14, paddingLeft: 14 }}>
                    {lyricsData.source}
                  </div>
                )}
              </>
            )
          ) : (
            <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
              <div style={{ fontSize: 14, fontWeight: 700, color: "rgba(255,255,255,0.65)", marginBottom: 6 }}>
                Playing Queue
              </div>
              {queue.map((item, idx) => {
                const isCur = idx === queueIndex;
                return (
                  <button
                    key={`${item.videoId}-${idx}`}
                    type="button"
                    onClick={() => playFromQueueIndex(idx)}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: 12,
                      padding: "9px 12px",
                      borderRadius: 14,
                      textAlign: "left",
                      background: isCur ? "rgba(250, 45, 72, 0.28)" : "rgba(255,255,255,0.04)",
                      border: isCur ? "1px solid rgba(250,45,72,0.45)" : "1px solid transparent",
                    }}
                  >
                    {item.thumbnail && (
                      <img
                        src={item.thumbnail}
                        alt={item.title}
                        referrerPolicy="no-referrer"
                        style={{ width: 42, height: 42, borderRadius: 10, objectFit: "cover" }}
                      />
                    )}
                    <div style={{ minWidth: 0, flex: 1 }}>
                      <div
                        style={{
                          fontSize: 14,
                          fontWeight: 600,
                          color: "#fff",
                          whiteSpace: "nowrap",
                          overflow: "hidden",
                          textOverflow: "ellipsis",
                        }}
                      >
                        {item.title}
                      </div>
                      <div
                        style={{
                          fontSize: 12.5,
                          color: "rgba(255,255,255,0.65)",
                          whiteSpace: "nowrap",
                          overflow: "hidden",
                          textOverflow: "ellipsis",
                        }}
                      >
                        {formatArtists(item.artists, item.subtitle)}
                      </div>
                    </div>
                    <span className="tabular" style={{ fontSize: 12, color: "rgba(255,255,255,0.55)" }}>
                      {item.duration || (item.durationSeconds ? formatTime(item.durationSeconds) : "")}
                    </span>
                  </button>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
