// context/SettingContext.jsx
// Per-device UI preferences, kept in localStorage. Settings > Preferences edits them;
// the topbar theme button and the sidebar read the same state, so they stay in sync.
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";

const SettingsContext = createContext(null);

const DARK_QUERY = "(prefers-color-scheme: dark)";
const MOTION_QUERY = "(prefers-reduced-motion: reduce)";

// localStorage keys. "theme" and "sidebarCollapsed" were already in use; index.html reads "theme".
const KEYS = {
  theme: "theme",                 // "light" | "dark"; missing = follow the system
  hoverExpand: "sidebarHoverExpand",
  collapsed: "sidebarCollapsed",
  reduceMotion: "reduceMotion",   // no longer set; cleared on load (animations follow the device)
};

const read = (key) => {
  try { return localStorage.getItem(key); } catch { return null; }
};
const write = (key, value) => {
  try {
    if (value === null) localStorage.removeItem(key);
    else localStorage.setItem(key, value);
  } catch { /* private mode etc. */ }
};
const matches = (query) => window.matchMedia(query).matches;

/** true while the OS setting for `query` is on; follows changes live. */
function useMediaQuery(query) {
  const [on, setOn] = useState(() => matches(query));
  useEffect(() => {
    const mql = window.matchMedia(query);
    const onChange = (e) => setOn(e.matches);
    mql.addEventListener("change", onChange);
    return () => mql.removeEventListener("change", onChange);
  }, [query]);
  return on;
}

export function SettingsProvider({ children }) {
  // "light" | "dark" | "system"
  const [theme, setTheme] = useState(() => {
    const t = read(KEYS.theme);
    return t === "light" || t === "dark" ? t : "system";
  });
  const [hoverExpand, setHoverExpand] = useState(() => read(KEYS.hoverExpand) !== "false");
  const [sidebarCollapsed, setSidebarCollapsed] = useState(() => read(KEYS.collapsed) === "true");

  const systemDark = useMediaQuery(DARK_QUERY);
  // animations follow the device's "reduce motion" setting; there is no in-app choice
  const reduceMotion = useMediaQuery(MOTION_QUERY);
  const isDark = theme === "dark" || (theme === "system" && systemDark);

  useEffect(() => {
    document.documentElement.classList.toggle("dark", isDark);
    write(KEYS.theme, theme === "system" ? null : theme);
  }, [isDark, theme]);

  useEffect(() => {
    document.documentElement.classList.toggle("reduce-motion", reduceMotion);
  }, [reduceMotion]);

  // drop a choice saved by the old Motion setting, so it can't stick with no way to change it
  useEffect(() => write(KEYS.reduceMotion, null), []);

  useEffect(() => write(KEYS.hoverExpand, String(hoverExpand)), [hoverExpand]);
  useEffect(() => write(KEYS.collapsed, String(sidebarCollapsed)), [sidebarCollapsed]);

  const resetPreferences = useCallback(() => {
    setTheme("system");
    setHoverExpand(true);
    setSidebarCollapsed(false);
  }, []);

  const value = useMemo(() => ({
    theme, setTheme, isDark,
    hoverExpand, setHoverExpand,
    sidebarCollapsed, setSidebarCollapsed,
    reduceMotion,
    resetPreferences,
  }), [theme, isDark, hoverExpand, sidebarCollapsed, reduceMotion, resetPreferences]);

  return <SettingsContext.Provider value={value}>{children}</SettingsContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components -- the hook belongs with its provider
export const useSettings = () => useContext(SettingsContext);
