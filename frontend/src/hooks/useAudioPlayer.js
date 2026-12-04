import { useCallback, useEffect, useRef, useState } from "react";
import { api, formatArtists } from "../api/client";
import { applyArtworkPalette } from "../utils/palette";

const IS_HOSTED_API = Boolean((import.meta.env.VITE_API_BASE_URL || "").trim());
const PROXY_START_TIMEOUT_MS = 2500;

let ytApiPromise = null;

function loadYouTubeIframeAPI() {
  if (window.YT && window.YT.Player) {
    return Promise.resolve(window.YT);
  }
  if (!ytApiPromise) {
    ytApiPromise = new Promise((resolve) => {
      const prev = window.onYouTubeIframeAPIReady;
      window.onYouTubeIframeAPIReady = () => {
        if (prev) prev();
        resolve(window.YT);
      };
      const script = document.createElement("script");
      script.src = "https://www.youtube.com/iframe_api";
      script.async = true;
      document.head.appendChild(script);
    });
  }
  return ytApiPromise;
}

export function useAudioPlayer({ onTrackPlayed }) {
  const audioRef = useRef(null);
  const ytPlayerRef = useRef(null);
  const embedContainerRef = useRef(null);
  const pollTimerRef = useRef(null);
  const proxyUnavailableRef = useRef(false);
  const proxyTimeoutRef = useRef(null);
  const activeTrackIdRef = useRef(null);

  const [queue, setQueue] = useState([]);
  const [queueIndex, setQueueIndex] = useState(-1);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [volume, setVolumeState] = useState(0.85);
  const [muted, setMuted] = useState(false);
  const [shuffle, setShuffle] = useState(false);
  const [repeat, setRepeat] = useState("off"); // off | all | one
  const [engine, setEngine] = useState(() => (IS_HOSTED_API ? "embed" : "proxy")); // proxy | embed
  const [preferredEngine, setPreferredEngine] = useState(() => (IS_HOSTED_API ? "embed" : "auto")); // auto | embed
  const [statusMessage, setStatusMessage] = useState("");

  const currentTrack = queueIndex >= 0 && queueIndex < queue.length ? queue[queueIndex] : null;
  const stateRef = useRef({
    queue,
    queueIndex,
    currentTrack,
    engine,
    repeat,
    shuffle,
    volume,
    muted,
    preferredEngine,
  });
  stateRef.current = {
    queue,
    queueIndex,
    currentTrack,
    engine,
    repeat,
    shuffle,
    volume,
    muted,
    preferredEngine,
  };

  const stopEmbedPolling = useCallback(() => {
    if (pollTimerRef.current) {
      clearInterval(pollTimerRef.current);
      pollTimerRef.current = null;
    }
  }, []);

  const clearProxyTimeout = useCallback(() => {
    if (proxyTimeoutRef.current) {
      clearTimeout(proxyTimeoutRef.current);
      proxyTimeoutRef.current = null;
    }
  }, []);

  useEffect(() => {
    if (IS_HOSTED_API) {
      loadYouTubeIframeAPI().catch(() => {});
    }
  }, []);

  const pauseEmbed = useCallback(() => {
    stopEmbedPolling();
    try {
      ytPlayerRef.current?.pauseVideo?.();
    } catch {
      // ignore
    }
  }, [stopEmbedPolling]);

  const pauseProxy = useCallback(() => {
    clearProxyTimeout();
    const audio = audioRef.current;
    if (audio) {
      audio.pause();
    }
  }, [clearProxyTimeout]);

  const startEmbedPlayback = useCallback(
    async (track, notice = "") => {
      if (!track?.videoId) return;
      pauseProxy();
      setEngine("embed");
      setIsBuffering(true);
      setStatusMessage(notice);

      try {
        const YT = await loadYouTubeIframeAPI();
        if (!embedContainerRef.current) return;

        const syncVolume = (player) => {
          const volPct = stateRef.current.muted ? 0 : Math.round(stateRef.current.volume * 100);
          player.setVolume(volPct);
        };

        const startPolling = (player) => {
          stopEmbedPolling();
          pollTimerRef.current = setInterval(() => {
            try {
              const ct = player.getCurrentTime?.();
              const dur = player.getDuration?.();
              if (Number.isFinite(ct)) setCurrentTime(ct);
              if (Number.isFinite(dur) && dur > 0) setDuration(dur);
            } catch {
              // ignore polling error
            }
          }, 250);
        };

        if (ytPlayerRef.current) {
          syncVolume(ytPlayerRef.current);
          ytPlayerRef.current.loadVideoById(track.videoId);
          startPolling(ytPlayerRef.current);
          return;
        }

        ytPlayerRef.current = new YT.Player(embedContainerRef.current, {
          height: "200",
          width: "356",
          videoId: track.videoId,
          playerVars: {
            autoplay: 1,
            controls: 1,
            playsinline: 1,
            rel: 0,
            modestbranding: 1,
          },
          events: {
            onReady: (ev) => {
              syncVolume(ev.target);
              ev.target.playVideo();
              startPolling(ev.target);
            },
            onStateChange: (ev) => {
              if (ev.data === YT.PlayerState.PLAYING) {
                setIsPlaying(true);
                setIsBuffering(false);
                const d = ev.target.getDuration?.();
                if (Number.isFinite(d) && d > 0) setDuration(d);
                startPolling(ev.target);
              } else if (ev.data === YT.PlayerState.PAUSED) {
                setIsPlaying(false);
                setIsBuffering(false);
              } else if (ev.data === YT.PlayerState.BUFFERING) {
                setIsBuffering(true);
              } else if (ev.data === YT.PlayerState.ENDED) {
                setIsPlaying(false);
                stopEmbedPolling();
                handleEndedRef.current?.();
              }
            },
            onError: () => {
              setIsBuffering(false);
              setIsPlaying(false);
              setStatusMessage("Track unavailable for embed playback.");
            },
          },
        });
      } catch {
        setIsBuffering(false);
        setStatusMessage("Unable to initialize YouTube Embed player.");
      }
    },
    [pauseProxy, stopEmbedPolling]
  );

  const startProxyPlayback = useCallback(
    async (track) => {
      if (!track?.videoId) return;
      pauseEmbed();
      clearProxyTimeout();
      setEngine("proxy");
      setIsBuffering(true);
      setStatusMessage("");
      const audio = audioRef.current;
      if (!audio) return;

      const requestedId = track.videoId;
      proxyTimeoutRef.current = setTimeout(() => {
        if (activeTrackIdRef.current !== requestedId || stateRef.current.engine !== "proxy") return;
        proxyUnavailableRef.current = true;
        audio.pause();
        audio.src = "";
        startEmbedPlayback(track, "Switched to YouTube Embed (stream timed out)");
      }, PROXY_START_TIMEOUT_MS);

      audio.src = api.streamUrl(requestedId);
      audio.volume = stateRef.current.muted ? 0 : stateRef.current.volume;
      try {
        await audio.play();
        if (activeTrackIdRef.current !== requestedId) return;
        clearProxyTimeout();
        setIsPlaying(true);
        setIsBuffering(false);
      } catch (err) {
        if (err?.name === "AbortError" || activeTrackIdRef.current !== requestedId) return;
        clearProxyTimeout();
        proxyUnavailableRef.current = true;
        await startEmbedPlayback(track, "Playing via YouTube Embed fallback");
      }
    },
    [clearProxyTimeout, pauseEmbed, startEmbedPlayback]
  );

  const loadAndPlayTrack = useCallback(
    async (track) => {
      if (!track?.videoId) return;
      activeTrackIdRef.current = track.videoId;
      clearProxyTimeout();
      setCurrentTime(0);
      setDuration(track.durationSeconds || 0);
      setStatusMessage("");
      onTrackPlayed?.(track);
      if (track.thumbnail) {
        applyArtworkPalette(track.thumbnail);
      }

      if (stateRef.current.preferredEngine === "embed" || proxyUnavailableRef.current) {
        await startEmbedPlayback(track);
        return;
      }

      await startProxyPlayback(track);
    },
    [clearProxyTimeout, onTrackPlayed, startEmbedPlayback, startProxyPlayback]
  );

  const handleEndedRef = useRef(null);

  const nextTrack = useCallback(async () => {
    const { queue: q, queueIndex: idx, repeat: rep, shuffle: shuf, currentTrack: cur } =
      stateRef.current;
    if (q.length === 0) return;

    if (rep === "one" && cur) {
      await loadAndPlayTrack(cur);
      return;
    }

    let nextIdx = idx + 1;
    if (shuf && q.length > 1) {
      let rand = Math.floor(Math.random() * q.length);
      if (rand === idx) rand = (idx + 1) % q.length;
      nextIdx = rand;
    }

    if (nextIdx < q.length) {
      setQueueIndex(nextIdx);
      await loadAndPlayTrack(q[nextIdx]);
      return;
    }

    if (rep === "all") {
      setQueueIndex(0);
      await loadAndPlayTrack(q[0]);
      return;
    }

    // Auto-extend queue via YouTube Music radio when reaching end of queue
    if (cur?.videoId) {
      try {
        const watch = await api.getWatch({ videoId: cur.videoId, radio: true, limit: 15 });
        const existingIds = new Set(q.map((t) => t.videoId));
        const fresh = (watch.tracks || []).filter((t) => t.videoId && !existingIds.has(t.videoId));
        if (fresh.length > 0) {
          const updated = [...q, ...fresh];
          setQueue(updated);
          setQueueIndex(q.length);
          await loadAndPlayTrack(updated[q.length]);
          return;
        }
      } catch {
        // ignore radio fetch error
      }
    }
    setIsPlaying(false);
  }, [loadAndPlayTrack]);

  handleEndedRef.current = nextTrack;

  const prevTrack = useCallback(async () => {
    const { queue: q, queueIndex: idx, currentTrack: cur } = stateRef.current;
    if (!cur) return;
    if (currentTime > 3) {
      if (engine === "embed") {
        ytPlayerRef.current?.seekTo?.(0, true);
      } else if (audioRef.current) {
        audioRef.current.currentTime = 0;
      }
      setCurrentTime(0);
      return;
    }
    if (idx > 0) {
      setQueueIndex(idx - 1);
      await loadAndPlayTrack(q[idx - 1]);
    } else {
      await loadAndPlayTrack(q[0]);
    }
  }, [currentTime, engine, loadAndPlayTrack]);

  // Setup persistent HTMLAudioElement listeners
  useEffect(() => {
    const audio = new Audio();
    audio.preload = "auto";
    audioRef.current = audio;

    const onTimeUpdate = () => {
      if (stateRef.current.engine === "proxy") {
        setCurrentTime(audio.currentTime || 0);
      }
    };
    const onDuration = () => {
      if (stateRef.current.engine === "proxy" && Number.isFinite(audio.duration) && audio.duration > 0) {
        setDuration(audio.duration);
      }
    };
    const onPlay = () => {
      if (stateRef.current.engine === "proxy") {
        clearProxyTimeout();
        setIsPlaying(true);
        setIsBuffering(false);
      }
    };
    const onPause = () => {
      if (stateRef.current.engine === "proxy") {
        setIsPlaying(false);
      }
    };
    const onWaiting = () => {
      if (stateRef.current.engine === "proxy") setIsBuffering(true);
    };
    const onCanPlay = () => {
      if (stateRef.current.engine === "proxy") {
        clearProxyTimeout();
        setIsBuffering(false);
      }
    };
    const onEnded = () => {
      if (stateRef.current.engine === "proxy") {
        handleEndedRef.current?.();
      }
    };
    const onError = () => {
      if (stateRef.current.engine === "proxy" && stateRef.current.currentTrack) {
        clearProxyTimeout();
        proxyUnavailableRef.current = true;
        startEmbedPlayback(stateRef.current.currentTrack, "Playing via YouTube Embed fallback");
      }
    };

    audio.addEventListener("timeupdate", onTimeUpdate);
    audio.addEventListener("durationchange", onDuration);
    audio.addEventListener("loadedmetadata", onDuration);
    audio.addEventListener("play", onPlay);
    audio.addEventListener("pause", onPause);
    audio.addEventListener("waiting", onWaiting);
    audio.addEventListener("canplay", onCanPlay);
    audio.addEventListener("ended", onEnded);
    audio.addEventListener("error", onError);

    return () => {
      clearProxyTimeout();
      stopEmbedPolling();
      audio.pause();
      audio.src = "";
      audio.removeEventListener("timeupdate", onTimeUpdate);
      audio.removeEventListener("durationchange", onDuration);
      audio.removeEventListener("loadedmetadata", onDuration);
      audio.removeEventListener("play", onPlay);
      audio.removeEventListener("pause", onPause);
      audio.removeEventListener("waiting", onWaiting);
      audio.removeEventListener("canplay", onCanPlay);
      audio.removeEventListener("ended", onEnded);
      audio.removeEventListener("error", onError);
    };
  }, [clearProxyTimeout, startEmbedPlayback, stopEmbedPolling]);

  const playTrack = useCallback(
    async (track, trackList = null) => {
      if (!track?.videoId) return;
      if (Array.isArray(trackList) && trackList.length > 0) {
        const playable = trackList.filter((t) => t?.videoId);
        const foundIdx = playable.findIndex((t) => t.videoId === track.videoId);
        if (foundIdx >= 0) {
          setQueue(playable);
          setQueueIndex(foundIdx);
        } else {
          setQueue([track, ...playable]);
          setQueueIndex(0);
        }
      } else {
        const existingIdx = stateRef.current.queue.findIndex(
          (t) => t.videoId === track.videoId
        );
        if (existingIdx >= 0) {
          setQueueIndex(existingIdx);
        } else {
          setQueue((prev) => [track, ...prev]);
          setQueueIndex(0);
        }
      }
      await loadAndPlayTrack(track);
    },
    [loadAndPlayTrack]
  );

  const togglePlayPause = useCallback(async () => {
    const cur = stateRef.current.currentTrack;
    if (!cur) return;
    if (stateRef.current.engine === "embed") {
      const p = ytPlayerRef.current;
      if (!p) return;
      if (isPlaying) {
        p.pauseVideo?.();
      } else {
        p.playVideo?.();
      }
      return;
    }

    const audio = audioRef.current;
    if (!audio) return;
    if (isPlaying) {
      audio.pause();
    } else {
      try {
        await audio.play();
      } catch {
        await startEmbedPlayback(cur);
      }
    }
  }, [isPlaying, startEmbedPlayback]);

  const seekTo = useCallback((seconds) => {
    const clamped = Math.max(0, seconds);
    setCurrentTime(clamped);
    if (stateRef.current.engine === "embed") {
      ytPlayerRef.current?.seekTo?.(clamped, true);
    } else if (audioRef.current) {
      audioRef.current.currentTime = clamped;
    }
  }, []);

  const setVolume = useCallback((val) => {
    const clamped = Math.max(0, Math.min(1, val));
    setVolumeState(clamped);
    if (clamped > 0 && stateRef.current.muted) setMuted(false);
    if (audioRef.current) audioRef.current.volume = clamped;
    try {
      ytPlayerRef.current?.setVolume?.(Math.round(clamped * 100));
    } catch {
      // ignore
    }
  }, []);

  const toggleMute = useCallback(() => {
    setMuted((prev) => {
      const next = !prev;
      const targetVol = next ? 0 : stateRef.current.volume;
      if (audioRef.current) audioRef.current.volume = targetVol;
      try {
        ytPlayerRef.current?.setVolume?.(Math.round(targetVol * 100));
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const addToQueue = useCallback((track, playNext = false) => {
    if (!track?.videoId) return;
    setQueue((prev) => {
      if (prev.length === 0) {
        setQueueIndex(0);
        loadAndPlayTrack(track);
        return [track];
      }
      const next = [...prev];
      const insertAt = playNext ? stateRef.current.queueIndex + 1 : next.length;
      next.splice(insertAt, 0, track);
      return next;
    });
  }, [loadAndPlayTrack]);

  const playFromQueueIndex = useCallback(
    async (idx) => {
      const q = stateRef.current.queue;
      if (idx < 0 || idx >= q.length) return;
      setQueueIndex(idx);
      await loadAndPlayTrack(q[idx]);
    },
    [loadAndPlayTrack]
  );

  const startRadio = useCallback(
    async (track) => {
      if (!track?.videoId) return;
      try {
        const watch = await api.getWatch({ videoId: track.videoId, radio: true, limit: 25 });
        const tracks = watch.tracks?.length ? watch.tracks : [track];
        setQueue(tracks);
        setQueueIndex(0);
        await loadAndPlayTrack(tracks[0]);
      } catch {
        await playTrack(track);
      }
    },
    [loadAndPlayTrack, playTrack]
  );

  const cycleRepeat = useCallback(() => {
    setRepeat((r) => (r === "off" ? "all" : r === "all" ? "one" : "off"));
  }, []);

  const switchEngineForCurrent = useCallback(
    async (mode) => {
      setPreferredEngine(mode);
      const cur = stateRef.current.currentTrack;
      if (!cur) return;
      if (mode === "embed") {
        await startEmbedPlayback(cur);
      } else {
        proxyUnavailableRef.current = false;
        await startProxyPlayback(cur);
      }
    },
    [startEmbedPlayback, startProxyPlayback]
  );

  // Sync Media Session API for OS media keys
  useEffect(() => {
    if (!("mediaSession" in navigator) || !currentTrack) return;
    navigator.mediaSession.metadata = new MediaMetadata({
      title: currentTrack.title,
      artist: formatArtists(currentTrack.artists, currentTrack.subtitle),
      album: currentTrack.album?.name || "YouTube Music",
      artwork: currentTrack.thumbnail
        ? [{ src: currentTrack.thumbnail, sizes: "544x544", type: "image/jpeg" }]
        : [],
    });
    navigator.mediaSession.setActionHandler("play", togglePlayPause);
    navigator.mediaSession.setActionHandler("pause", togglePlayPause);
    navigator.mediaSession.setActionHandler("previoustrack", prevTrack);
    navigator.mediaSession.setActionHandler("nexttrack", nextTrack);
  }, [currentTrack, nextTrack, prevTrack, togglePlayPause]);

  return {
    queue,
    queueIndex,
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
    preferredEngine,
    statusMessage,
    embedContainerRef,
    playTrack,
    togglePlayPause,
    nextTrack,
    prevTrack,
    seekTo,
    setVolume,
    toggleMute,
    addToQueue,
    playFromQueueIndex,
    startRadio,
    setShuffle,
    cycleRepeat,
    switchEngineForCurrent,
  };
}
