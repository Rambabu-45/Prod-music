import React, { useEffect, useRef, useState } from "react";
import {
  ChevronLeft,
  ChevronRight,
  Moon,
  Search,
  Sun,
  UserCheck,
  UserPlus,
  X,
} from "lucide-react";
import { api } from "../api/client";

export default function TopBar({
  canGoBack,
  canGoForward,
  onBack,
  onForward,
  searchQuery,
  onSearchSubmit,
  theme,
  onToggleTheme,
  authStatus,
  onOpenAuth,
}) {
  const [draft, setDraft] = useState(searchQuery || "");
  const [suggestions, setSuggestions] = useState([]);
  const [focused, setFocused] = useState(false);
  const inputRef = useRef(null);

  useEffect(() => {
    setDraft(searchQuery || "");
  }, [searchQuery]);

  // Global Cmd/Ctrl + K focus shortcut
  useEffect(() => {
    const onKey = (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        inputRef.current?.focus();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  useEffect(() => {
    const q = draft.trim();
    if (!q || !focused) {
      setSuggestions([]);
      return;
    }
    const timer = setTimeout(async () => {
      try {
        const res = await api.suggestions(q);
        setSuggestions((res.suggestions || []).slice(0, 6));
      } catch {
        setSuggestions([]);
      }
    }, 200);
    return () => clearTimeout(timer);
  }, [draft, focused]);

  const submitQuery = (val) => {
    const q = val.trim();
    if (!q) return;
    setFocused(false);
    setSuggestions([]);
    onSearchSubmit(q);
  };

  return (
    <header className="topbar">
      <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
        <button
          type="button"
          className="liquid-pill"
          disabled={!canGoBack}
          onClick={onBack}
          title="Back"
          style={{
            width: 34,
            height: 34,
            display: "grid",
            placeItems: "center",
            opacity: canGoBack ? 1 : 0.38,
          }}
        >
          <ChevronLeft size={18} />
        </button>
        <button
          type="button"
          className="liquid-pill"
          disabled={!canGoForward}
          onClick={onForward}
          title="Forward"
          style={{
            width: 34,
            height: 34,
            display: "grid",
            placeItems: "center",
            opacity: canGoForward ? 1 : 0.38,
          }}
        >
          <ChevronRight size={18} />
        </button>
      </div>

      <form
        className="search-capsule"
        onSubmit={(e) => {
          e.preventDefault();
          submitQuery(draft);
        }}
      >
        <div className="search-input-wrap">
          <Search size={16} style={{ color: "var(--text-tertiary)", flexShrink: 0 }} />
          <input
            ref={inputRef}
            type="text"
            value={draft}
            placeholder="Search songs, artists, albums, lyrics… (Ctrl+K)"
            onFocus={() => setFocused(true)}
            onBlur={() => setTimeout(() => setFocused(false), 160)}
            onChange={(e) => setDraft(e.target.value)}
          />
          {draft && (
            <button
              type="button"
              onClick={() => {
                setDraft("");
                setSuggestions([]);
              }}
              style={{ color: "var(--text-tertiary)", display: "grid", placeItems: "center" }}
            >
              <X size={15} />
            </button>
          )}
        </div>

        {focused && suggestions.length > 0 && (
          <div className="suggestions-dropdown liquid-glass-elevated">
            {suggestions.map((item) => (
              <button
                key={item}
                type="button"
                className="suggestion-row"
                onMouseDown={(e) => {
                  e.preventDefault();
                  setDraft(item);
                  submitQuery(item);
                }}
              >
                <Search size={14} style={{ color: "var(--text-tertiary)" }} />
                <span>{item}</span>
              </button>
            ))}
          </div>
        )}
      </form>

      <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
        <button
          type="button"
          className="liquid-pill"
          onClick={onToggleTheme}
          title={theme === "dark" ? "Switch to Frost Light Glass" : "Switch to Obsidian Dark Glass"}
          style={{ width: 36, height: 36, display: "grid", placeItems: "center" }}
        >
          {theme === "dark" ? <Sun size={16} /> : <Moon size={16} />}
        </button>

        <button
          type="button"
          className="liquid-pill"
          onClick={onOpenAuth}
          style={{
            height: 36,
            padding: "0 14px",
            display: "flex",
            alignItems: "center",
            gap: 8,
            fontSize: 13,
            fontWeight: 600,
          }}
        >
          {authStatus?.authenticated ? (
            <>
              <UserCheck size={15} style={{ color: "#34d399" }} />
              <span>{authStatus.account?.accountName || "Account"}</span>
            </>
          ) : (
            <>
              <UserPlus size={15} style={{ color: "var(--accent)" }} />
              <span>Sign In</span>
            </>
          )}
        </button>
      </div>
    </header>
  );
}
