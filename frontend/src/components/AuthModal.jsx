import React, { useState } from "react";
import { CheckCircle2, KeyRound, LogOut, ShieldCheck, X } from "lucide-react";
import { api } from "../api/client";

export default function AuthModal({ open, onClose, authStatus, onAuthUpdated }) {
  const [tab, setTab] = useState("browser");
  const [headersRaw, setHeadersRaw] = useState("");
  const [oauthJson, setOauthJson] = useState("");
  const [clientId, setClientId] = useState("");
  const [clientSecret, setClientSecret] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  if (!open) return null;

  const handleBrowserSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError("");
    try {
      const status = await api.authBrowser(headersRaw);
      onAuthUpdated(status);
      setHeadersRaw("");
      onClose();
    } catch (err) {
      setError(err.message || "Failed to connect with browser headers.");
    } finally {
      setLoading(false);
    }
  };

  const handleOAuthSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError("");
    try {
      const status = await api.authOAuth(oauthJson, clientId, clientSecret);
      onAuthUpdated(status);
      setOauthJson("");
      onClose();
    } catch (err) {
      setError(err.message || "Failed to verify OAuth JSON.");
    } finally {
      setLoading(false);
    }
  };

  const handleSignOut = async () => {
    setLoading(true);
    setError("");
    try {
      const status = await api.signOut();
      onAuthUpdated(status);
      onClose();
    } catch (err) {
      setError(err.message || "Failed to sign out.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div
        className="modal-card liquid-glass-elevated"
        onClick={(e) => e.stopPropagation()}
      >
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <KeyRound size={20} style={{ color: "var(--accent)" }} />
            <h2 style={{ fontSize: 19, fontWeight: 700 }}>Connect YouTube Music</h2>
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

        {authStatus?.authenticated ? (
          <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
            <div
              style={{
                padding: 16,
                borderRadius: 18,
                background: "rgba(52, 211, 153, 0.14)",
                border: "1px solid rgba(52, 211, 153, 0.35)",
                display: "flex",
                alignItems: "center",
                gap: 12,
              }}
            >
              <CheckCircle2 size={22} style={{ color: "#34d399", flexShrink: 0 }} />
              <div>
                <div style={{ fontWeight: 700 }}>
                  {authStatus.account?.accountName || "Connected Account"}
                </div>
                <div style={{ fontSize: 12.5, color: "var(--text-secondary)" }}>
                  Auth mode: {authStatus.mode}
                  {authStatus.account?.channelHandle ? ` · ${authStatus.account.channelHandle}` : ""}
                </div>
              </div>
            </div>

            <button
              type="button"
              className="liquid-pill"
              disabled={loading}
              onClick={handleSignOut}
              style={{
                padding: "10px 16px",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                gap: 8,
                fontWeight: 600,
                color: "#fca5a5",
              }}
            >
              <LogOut size={16} />
              <span>Sign Out &amp; Return to Guest Mode</span>
            </button>
          </div>
        ) : (
          <>
            <p style={{ fontSize: 13.5, color: "var(--text-secondary)", lineHeight: 1.45 }}>
              Guest browsing works without signing in. Connect your YouTube Music account locally
              (stored only in <code>backend/.auth/auth.json</code>) to sync liked songs, saved albums,
              artists, and playlists.
            </p>

            <div className="chip-row">
              <button
                type="button"
                className={`liquid-pill ${tab === "browser" ? "liquid-pill-active" : ""}`}
                onClick={() => setTab("browser")}
                style={{ padding: "7px 14px", fontSize: 13, fontWeight: 600 }}
              >
                Browser Headers (Recommended)
              </button>
              <button
                type="button"
                className={`liquid-pill ${tab === "oauth" ? "liquid-pill-active" : ""}`}
                onClick={() => setTab("oauth")}
                style={{ padding: "7px 14px", fontSize: 13, fontWeight: 600 }}
              >
                OAuth JSON
              </button>
            </div>

            {error && (
              <div
                style={{
                  padding: 12,
                  borderRadius: 14,
                  background: "rgba(239, 68, 68, 0.16)",
                  border: "1px solid rgba(239, 68, 68, 0.35)",
                  fontSize: 13,
                  color: "#fca5a5",
                }}
              >
                {error}
              </div>
            )}

            {tab === "browser" ? (
              <form onSubmit={handleBrowserSubmit} style={{ display: "flex", flexDirection: "column", gap: 12 }}>
                <div style={{ fontSize: 12.5, color: "var(--text-secondary)", lineHeight: 1.5 }}>
                  1. Open <strong>music.youtube.com</strong> signed in, press <strong>F12 → Network</strong>.<br />
                  2. Filter for <code>browse</code>, click any <code>POST browse</code> request.<br />
                  3. Copy the <strong>Request Headers</strong> (or paste a <code>browser.json</code>) below:
                </div>

                <textarea
                  rows={7}
                  value={headersRaw}
                  onChange={(e) => setHeadersRaw(e.target.value)}
                  placeholder={"accept: */*\nauthorization: SAPISIDHASH ...\ncookie: ...\nx-goog-authuser: 0"}
                  style={{
                    width: "100%",
                    borderRadius: 16,
                    padding: 12,
                    background: "rgba(0,0,0,0.28)",
                    border: "1px solid var(--glass-border)",
                    outline: "none",
                    fontSize: 12.5,
                    fontFamily: "monospace",
                  }}
                />

                <button
                  type="submit"
                  disabled={loading || !headersRaw.trim()}
                  className="liquid-pill liquid-pill-active"
                  style={{
                    padding: "11px 18px",
                    fontWeight: 700,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    gap: 8,
                  }}
                >
                  <ShieldCheck size={16} />
                  <span>{loading ? "Verifying…" : "Save & Connect"}</span>
                </button>
              </form>
            ) : (
              <form onSubmit={handleOAuthSubmit} style={{ display: "flex", flexDirection: "column", gap: 10 }}>
                <textarea
                  rows={6}
                  value={oauthJson}
                  onChange={(e) => setOauthJson(e.target.value)}
                  placeholder='Paste your oauth.json contents here ({"access_token": "...", ...})'
                  style={{
                    width: "100%",
                    borderRadius: 16,
                    padding: 12,
                    background: "rgba(0,0,0,0.28)",
                    border: "1px solid var(--glass-border)",
                    outline: "none",
                    fontSize: 12.5,
                    fontFamily: "monospace",
                  }}
                />
                <input
                  type="text"
                  value={clientId}
                  onChange={(e) => setClientId(e.target.value)}
                  placeholder="Optional Google OAuth Client ID"
                  style={{
                    borderRadius: 12,
                    padding: "9px 12px",
                    background: "rgba(0,0,0,0.25)",
                    border: "1px solid var(--glass-border)",
                    outline: "none",
                    fontSize: 13,
                  }}
                />
                <input
                  type="password"
                  value={clientSecret}
                  onChange={(e) => setClientSecret(e.target.value)}
                  placeholder="Optional Google OAuth Client Secret"
                  style={{
                    borderRadius: 12,
                    padding: "9px 12px",
                    background: "rgba(0,0,0,0.25)",
                    border: "1px solid var(--glass-border)",
                    outline: "none",
                    fontSize: 13,
                  }}
                />
                <button
                  type="submit"
                  disabled={loading || !oauthJson.trim()}
                  className="liquid-pill liquid-pill-active"
                  style={{ padding: "11px 18px", fontWeight: 700 }}
                >
                  {loading ? "Verifying…" : "Connect via OAuth JSON"}
                </button>
              </form>
            )}
          </>
        )}
      </div>
    </div>
  );
}
