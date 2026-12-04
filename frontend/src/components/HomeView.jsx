import React, { useEffect, useState } from "react";
import { Globe2, Play, Radio, Shuffle, Sparkles } from "lucide-react";
import { api, formatArtists } from "../api/client";
import MediaCard from "./MediaCard";
import TrackRow from "./TrackRow";

const CHART_COUNTRIES = [
  { code: "ZZ", label: "Global" },
  { code: "US", label: "United States" },
  { code: "GB", label: "United Kingdom" },
  { code: "IN", label: "India" },
  { code: "JP", label: "Japan" },
  { code: "KR", label: "South Korea" },
  { code: "DE", label: "Germany" },
  { code: "FR", label: "France" },
  { code: "BR", label: "Brazil" },
  { code: "CA", label: "Canada" },
];

export default function HomeView({
  mode, // "home" | "browse" | "radio"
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
}) {
  const [homeShelves, setHomeShelves] = useState([]);
  const [charts, setCharts] = useState({ sections: [] });
  const [country, setCountry] = useState("ZZ");
  const [moods, setMoods] = useState([]);
  const [selectedMood, setSelectedMood] = useState(null);
  const [moodPlaylists, setMoodPlaylists] = useState([]);
  const [loading, setLoading] = useState(true);
  const [moodLoading, setMoodLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;
    async function load() {
      setLoading(true);
      setError("");
      try {
        if (mode === "home") {
          const [homeRes, chartsRes] = await Promise.all([
            api.getHome(6).catch(() => ({ shelves: [] })),
            api.getCharts(country).catch(() => ({ sections: [] })),
          ]);
          if (cancelled) return;
          setHomeShelves(homeRes.shelves || []);
          setCharts(chartsRes);
        } else if (mode === "browse") {
          const chartsRes = await api.getCharts(country);
          if (!cancelled) setCharts(chartsRes);
        } else if (mode === "radio") {
          const moodsRes = await api.getMoods();
          if (cancelled) return;
          const cats = moodsRes.categories || [];
          setMoods(cats);
          const firstItem = cats[0]?.items?.[0];
          if (firstItem && !selectedMood) {
            setSelectedMood(firstItem);
          }
        }
      } catch (err) {
        if (!cancelled) setError(err.message || "Failed to load YouTube Music data.");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }
    load();
    return () => {
      cancelled = true;
    };
  }, [mode, country]);

  useEffect(() => {
    if (mode !== "radio" || !selectedMood?.params) return;
    let cancelled = false;
    setMoodLoading(true);
    api
      .getMoodPlaylists(selectedMood.params)
      .then((res) => {
        if (!cancelled) setMoodPlaylists(res.playlists || []);
      })
      .catch(() => {
        if (!cancelled) setMoodPlaylists([]);
      })
      .finally(() => {
        if (!cancelled) setMoodLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [mode, selectedMood]);

  // Hero pick from charts/home
  const trendingSongs =
    charts.sections?.find((s) => s.key === "songs")?.items ||
    charts.sections?.find((s) => s.key === "trending")?.items ||
    charts.sections?.find((s) => s.key === "videos")?.items ||
    [];
  const heroTrack = trendingSongs[0] || homeShelves[0]?.contents?.find((c) => c.videoId);

  if (loading) {
    return (
      <div style={{ display: "grid", placeItems: "center", minHeight: 320, gap: 12 }}>
        <div className="spinner" style={{ width: 28, height: 28 }} />
        <div style={{ fontSize: 13.5, color: "var(--text-secondary)" }}>
          Tuning into YouTube Music…
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="liquid-glass" style={{ borderRadius: 22, padding: 24 }}>
        <div style={{ fontWeight: 700, marginBottom: 6 }}>Couldn&apos;t load feed</div>
        <div style={{ fontSize: 13.5, color: "var(--text-secondary)" }}>{error}</div>
      </div>
    );
  }

  if (mode === "radio") {
    return (
      <div style={{ display: "flex", flexDirection: "column", gap: 28 }}>
        <div>
          <div className="section-header">
            <div>
              <h1 className="section-title" style={{ fontSize: 28 }}>
                Moods &amp; Radio
              </h1>
              <p className="section-sub">
                Select any mood or genre pill to explore curated playlists &amp; radio mixes.
              </p>
            </div>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 18 }}>
            {moods.map((cat) => (
              <div key={cat.title}>
                <div
                  style={{
                    fontSize: 13,
                    fontWeight: 700,
                    color: "var(--text-tertiary)",
                    textTransform: "uppercase",
                    letterSpacing: "0.06em",
                    marginBottom: 8,
                  }}
                >
                  {cat.title}
                </div>
                <div className="chip-row">
                  {cat.items.map((m) => {
                    const active = selectedMood?.params === m.params;
                    return (
                      <button
                        key={m.params}
                        type="button"
                        className={`liquid-pill ${active ? "liquid-pill-active" : ""}`}
                        onClick={() => setSelectedMood(m)}
                        style={{ padding: "8px 16px", fontSize: 13.5, fontWeight: 600 }}
                      >
                        {m.title}
                      </button>
                    );
                  })}
                </div>
              </div>
            ))}
          </div>
        </div>

        {selectedMood && (
          <div>
            <div className="section-header">
              <h2 className="section-title">{selectedMood.title}</h2>
              {moodLoading && <div className="spinner" />}
            </div>
            <div className="media-grid">
              {moodPlaylists.map((pl, idx) => (
                <MediaCard
                  key={`${pl.playlistId || pl.browseId || idx}`}
                  item={pl}
                  onOpen={onOpenItem}
                  onPlay={(item) => onPlayTrack(item, moodPlaylists)}
                />
              ))}
            </div>
          </div>
        )}
      </div>
    );
  }

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 30 }}>
      {mode === "home" && heroTrack && (
        <section className="hero-banner liquid-glass">
          <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
            <div
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: 6,
                width: "fit-content",
                padding: "5px 12px",
                borderRadius: 999,
                background: "var(--accent-soft)",
                border: "1px solid rgba(250, 45, 72, 0.36)",
                fontSize: 12,
                fontWeight: 700,
                color: "var(--accent)",
              }}
            >
              <Sparkles size={13} />
              <span>Spotlight Now</span>
            </div>

            <h1 style={{ fontSize: 32, fontWeight: 800, letterSpacing: "-0.03em", lineHeight: 1.12 }}>
              {heroTrack.title}
            </h1>
            <p style={{ fontSize: 15, color: "var(--text-secondary)" }}>
              {formatArtists(heroTrack.artists, heroTrack.subtitle)}
            </p>

            <div style={{ display: "flex", flexWrap: "wrap", gap: 10, marginTop: 4 }}>
              <button
                type="button"
                className="liquid-pill liquid-pill-active"
                onClick={() => onPlayTrack(heroTrack, trendingSongs)}
                style={{
                  padding: "10px 20px",
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                  fontSize: 14,
                  fontWeight: 700,
                }}
              >
                <Play size={16} fill="currentColor" />
                <span>Play Now</span>
              </button>

              <button
                type="button"
                className="liquid-pill"
                onClick={() => onStartRadio(heroTrack)}
                style={{
                  padding: "10px 18px",
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                  fontSize: 14,
                  fontWeight: 600,
                }}
              >
                <Radio size={15} />
                <span>Create Station</span>
              </button>

              {trendingSongs.length > 1 && (
                <button
                  type="button"
                  className="liquid-pill"
                  onClick={() => {
                    const rand =
                      trendingSongs[Math.floor(Math.random() * trendingSongs.length)];
                    onPlayTrack(rand, trendingSongs);
                  }}
                  style={{
                    padding: "10px 18px",
                    display: "flex",
                    alignItems: "center",
                    gap: 8,
                    fontSize: 14,
                    fontWeight: 600,
                  }}
                >
                  <Shuffle size={15} />
                  <span>Shuffle Top</span>
                </button>
              )}
            </div>
          </div>

          {heroTrack.thumbnail && (
            <img
              src={heroTrack.thumbnail}
              alt={heroTrack.title}
              referrerPolicy="no-referrer"
              style={{
                width: 196,
                height: 196,
                borderRadius: 22,
                objectFit: "cover",
                boxShadow: "0 20px 50px rgba(0,0,0,0.45)",
              }}
            />
          )}
        </section>
      )}

      {(mode === "browse" || mode === "home") && (
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 12 }}>
          <h2 className="section-title" style={{ fontSize: mode === "browse" ? 28 : 22 }}>
            {mode === "browse" ? "Browse & Top Charts" : "Top Charts"}
          </h2>

          <label
            className="liquid-pill"
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 8,
              padding: "7px 14px",
              fontSize: 13,
              fontWeight: 600,
            }}
          >
            <Globe2 size={15} style={{ color: "var(--accent)" }} />
            <select
              value={country}
              onChange={(e) => setCountry(e.target.value)}
              style={{
                background: "transparent",
                border: "none",
                outline: "none",
                cursor: "pointer",
              }}
            >
              {CHART_COUNTRIES.map((c) => (
                <option key={c.code} value={c.code} style={{ color: "#111" }}>
                  {c.label}
                </option>
              ))}
            </select>
          </label>
        </div>
      )}

      {mode === "home" &&
        homeShelves.map((shelf, sIdx) => (
          <section key={`${shelf.title}-${sIdx}`}>
            <div className="section-header">
              <h2 className="section-title">{shelf.title}</h2>
            </div>
            <div className="media-grid">
              {shelf.contents.slice(0, 12).map((item, idx) => (
                <MediaCard
                  key={`${item.videoId || item.browseId || item.playlistId || idx}`}
                  item={item}
                  onOpen={onOpenItem}
                  onPlay={(clicked) =>
                    onPlayTrack(
                      clicked,
                      shelf.contents.filter((c) => c.videoId)
                    )
                  }
                />
              ))}
            </div>
          </section>
        ))}

      {charts.sections?.map((section) => {
        const hasPlayableTracks = Boolean(section.items?.some((it) => it.videoId));
        return (
          <section key={section.key}>
            <div className="section-header">
              <h2 className="section-title">{section.title}</h2>
              {section.playlist && (
                <button
                  type="button"
                  className="liquid-pill"
                  onClick={() =>
                    onOpenItem({
                      resultType: "playlist",
                      playlistId: section.playlist,
                      title: section.title,
                    })
                  }
                  style={{ padding: "6px 14px", fontSize: 12.5, fontWeight: 600 }}
                >
                  Open Playlist
                </button>
              )}
            </div>

            {hasPlayableTracks ? (
              <div className="liquid-glass" style={{ borderRadius: 22, padding: 10 }}>
                <div className="track-list">
                  {section.items.slice(0, 12).map((track, idx) => (
                    <TrackRow
                      key={`${track.videoId || idx}`}
                      track={track}
                      index={idx}
                      isCurrent={currentTrack?.videoId === track.videoId}
                      isPlaying={isPlaying}
                      isFavorite={isFavoriteFn(track.videoId)}
                      onPlay={(t) => onPlayTrack(t, section.items)}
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
            ) : (
              <div className="media-grid">
                {section.items.slice(0, 12).map((item, idx) => (
                  <MediaCard
                    key={`${item.browseId || item.videoId || idx}`}
                    item={item}
                    onOpen={onOpenItem}
                    onPlay={(clicked) => onPlayTrack(clicked, section.items)}
                  />
                ))}
              </div>
            )}
          </section>
        );
      })}
    </div>
  );
}
