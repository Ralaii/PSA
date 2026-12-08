import { useSettings } from "@/context/SettingContext";

// The theme lives in SettingsContext so the topbar button and Settings > Preferences agree.
// Toggling picks an explicit light/dark (it stops following the system).
function useTheme() {
  const { isDark, setTheme } = useSettings();
  const toggleTheme = () => setTheme(isDark ? "light" : "dark");
  return { isDark, toggleTheme };
}

export default useTheme;
