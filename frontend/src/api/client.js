const API_BASE = `${(import.meta.env.VITE_API_BASE_URL || "").replace(/\/+$/, "")}/api`;

async function request(path, options = {}) {
  const res = await fetch(`${API_BASE}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    ...options,
  });
  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    try {
      const data = await res.json();
      if (data?.detail) msg = data.detail;
    } catch {
      // ignore non-JSON error
    }
    throw new Error(msg);
  }
  return res.json();
}

export const api = {
  health: () => request("/health"),
  authStatus: () => request("/auth/status"),
  authBrowser: (headersRaw) =>
    request("/auth/browser", {
      method: "POST",
      body: JSON.stringify({ headers_raw: headersRaw }),
    }),
  authOAuth: (oauthJson, clientId, clientSecret) =>
    request("/auth/oauth", {
      method: "POST",
      body: JSON.stringify({
        oauth_json: oauthJson,
        client_id: clientId || null,
        client_secret: clientSecret || null,
      }),
    }),
  signOut: () => request("/auth/signout", { method: "POST" }),

  getHome: (limit = 8) => request(`/home?limit=${limit}`),
  getCharts: (country = "ZZ") =>
    request(`/charts?country=${encodeURIComponent(country)}`),
  getMoods: () => request("/moods"),
  getMoodPlaylists: (params) =>
    request(`/moods/playlists?params=${encodeURIComponent(params)}`),

  search: (q, filter = null, limit = 25) => {
    const qs = new URLSearchParams({ q, limit: String(limit) });
    if (filter) qs.set("filter", filter);
    return request(`/search?${qs.toString()}`);
  },
  suggestions: (q) =>
    request(`/suggestions?q=${encodeURIComponent(q)}`),

  getAlbum: (browseId) =>
    request(`/album/${encodeURIComponent(browseId)}`),
  getPlaylist: (playlistId) =>
    request(`/playlist/${encodeURIComponent(playlistId)}`),
  getArtist: (channelId) =>
    request(`/artist/${encodeURIComponent(channelId)}`),
  getWatch: ({ videoId, playlistId, radio = true, shuffle = false, limit = 25 }) => {
    const qs = new URLSearchParams({
      radio: String(radio),
      shuffle: String(shuffle),
      limit: String(limit),
    });
    if (videoId) qs.set("video_id", videoId);
    if (playlistId) qs.set("playlist_id", playlistId);
    return request(`/watch?${qs.toString()}`);
  },
  getLyrics: (videoId, meta = null) => {
    const qs = new URLSearchParams();
    if (meta?.title) qs.set("title", meta.title);
    if (meta?.artist) qs.set("artist", meta.artist);
    if (meta?.durationSeconds) qs.set("duration", String(Math.round(meta.durationSeconds)));
    const suffix = qs.toString() ? `?${qs.toString()}` : "";
    return request(`/lyrics/${encodeURIComponent(videoId)}${suffix}`);
  },

  getLibrary: () => request("/library"),
  rateSong: (videoId, rating) =>
    request("/library/rate", {
      method: "POST",
      body: JSON.stringify({ videoId, rating }),
    }),
  createPlaylist: (title, description = "", videoIds = null) =>
    request("/library/playlists", {
      method: "POST",
      body: JSON.stringify({ title, description, videoIds }),
    }),
  addPlaylistItems: (playlistId, videoIds) =>
    request(`/library/playlists/${encodeURIComponent(playlistId)}/items`, {
      method: "POST",
      body: JSON.stringify({ videoIds }),
    }),

  streamUrl: (videoId) => `${API_BASE}/stream/${encodeURIComponent(videoId)}`,
  artworkProxyUrl: (url) =>
    url ? `${API_BASE}/artwork?url=${encodeURIComponent(url)}` : "",
};

export function formatTime(seconds) {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const mins = Math.floor(seconds / 60);
  const secs = Math.floor(seconds % 60);
  return `${mins}:${secs.toString().padStart(2, "0")}`;
}

export function formatArtists(artists, fallback = "") {
  if (Array.isArray(artists) && artists.length > 0) {
    return artists.map((a) => a.name).filter(Boolean).join(", ");
  }
  return fallback || "Unknown Artist";
}

// Local storage library store for Guest / instant favorites & playlists
const STORAGE_KEY = "liquid_glass_music_local_v1";

export function loadLocalStore() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) return JSON.parse(raw);
  } catch {
    // ignore storage errors
  }
  return { favorites: [], recents: [], playlists: [] };
}

export function saveLocalStore(store) {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(store));
  } catch {
    // ignore storage errors
  }
}
