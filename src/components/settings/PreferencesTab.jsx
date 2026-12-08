import { Check, Monitor, Moon, PanelLeft, RotateCcw, Sparkles, Sun } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useSettings } from "@/context/SettingContext";
import { SettingRow, SettingsSection, Toggle } from "./SettingsUi";

const HOVER_QUERY = "(hover: hover) and (min-width: 768px)";

// ---------- Appearance ----------

/** A tiny drawing of the app (sidebar + topbar + cards) in light or dark. */
function MiniApp({ dark }) {
  const c = dark
    ? { bg: "bg-zinc-900", side: "bg-zinc-800", bar: "bg-zinc-700", card: "bg-zinc-800", line: "bg-zinc-600", accent: "bg-blue-400" }
    : { bg: "bg-zinc-100", side: "bg-zinc-200", bar: "bg-white", card: "bg-white", line: "bg-zinc-300", accent: "bg-blue-600" };
  return (
    <div className={`flex h-full w-full ${c.bg}`}>
      <div className={`flex w-1/4 flex-col gap-1 p-1.5 ${c.side}`}>
        <span className={`h-1.5 w-3/4 rounded-full ${c.accent}`} />
        <span className={`h-1 w-full rounded-full ${c.line}`} />
        <span className={`h-1 w-2/3 rounded-full ${c.line}`} />
        <span className={`h-1 w-3/4 rounded-full ${c.line}`} />
      </div>
      <div className="flex flex-1 flex-col gap-1.5 p-1.5">
        <span className={`h-2.5 w-full rounded ${c.bar}`} />
        <div className={`flex-1 space-y-1 rounded p-1.5 ${c.card}`}>
          <span className={`block h-1 w-2/3 rounded-full ${c.line}`} />
          <span className={`block h-1 w-1/2 rounded-full ${c.line}`} />
          <span className={`block h-1 w-3/4 rounded-full ${c.line}`} />
        </div>
      </div>
    </div>
  );
}

const THEMES = [
  { value: "light", label: "Light", icon: Sun, preview: <MiniApp /> },
  { value: "dark", label: "Dark", icon: Moon, preview: <MiniApp dark /> },
  {
    value: "system",
    label: "Match device",
    icon: Monitor,
    // left half light, right half dark
    preview: (
      <div className="relative h-full w-full">
        <MiniApp />
        <div className="absolute inset-0 [clip-path:polygon(55%_0,100%_0,100%_100%,45%_100%)]">
          <MiniApp dark />
        </div>
      </div>
    ),
  },
];

function ThemePicker() {
  const { theme, setTheme, isDark } = useSettings();

  // arrow keys move between the cards, like a native radio group
  const onKeyDown = (e) => {
    const i = THEMES.findIndex((t) => t.value === theme);
    const step = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[e.key];
    if (!step) return;
    e.preventDefault();
    const next = THEMES[(i + step + THEMES.length) % THEMES.length];
    setTheme(next.value);
    e.currentTarget.querySelector(`[data-value="${next.value}"]`)?.focus();
  };

  return (
    <div className="px-5 py-4">
      <p id="theme-label" className="font-medium text-zinc-900 dark:text-zinc-100">Theme</p>
      <p className="mt-0.5 text-sm text-zinc-500 dark:text-zinc-400">
        {theme === "system"
          ? `Follows your device's setting. It's ${isDark ? "dark" : "light"} right now.`
          : "Choose how the app looks. The moon button in the top bar switches it too."}
      </p>

      <div role="radiogroup" aria-labelledby="theme-label" onKeyDown={onKeyDown} className="mt-4 grid grid-cols-3 gap-3 sm:max-w-xl">
        {THEMES.map((t) => {
          const selected = theme === t.value;
          const Icon = t.icon;
          return (
            <button
              key={t.value}
              type="button"
              role="radio"
              aria-checked={selected}
              tabIndex={selected ? 0 : -1}
              data-value={t.value}
              onClick={() => setTheme(t.value)}
              className="group cursor-pointer text-left outline-none"
            >
              <div
                className={`relative aspect-[16/10] overflow-hidden rounded-lg ring-2 transition ${
                  selected
                    ? "ring-blue-600 dark:ring-blue-400"
                    : "ring-zinc-200 group-hover:ring-zinc-300 dark:ring-zinc-700 dark:group-hover:ring-zinc-600"
                } group-focus-visible:ring-offset-2 group-focus-visible:ring-offset-white dark:group-focus-visible:ring-offset-zinc-900`}
              >
                {t.preview}
                {selected && (
                  <span className="absolute right-1.5 top-1.5 flex size-5 items-center justify-center rounded-full bg-blue-600 text-white shadow dark:bg-blue-500">
                    <Check className="size-3" strokeWidth={3} />
                  </span>
                )}
              </div>
              <span className={`mt-2 flex items-center gap-1.5 text-sm ${selected ? "font-medium text-zinc-900 dark:text-zinc-100" : "text-zinc-600 dark:text-zinc-400"}`}>
                <Icon className="size-3.5" />
                {t.label}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}

// ---------- Motion ----------

const MOTION_OPTIONS = [
  { value: "system", label: "Match device" },
  { value: "on", label: "Reduce" },
  { value: "off", label: "Full" },
];

function MotionPicker() {
  const { motion, setMotion, systemReducedMotion } = useSettings();
  return (
    <div className="flex flex-col gap-3 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:gap-6">
      <div className="min-w-0">
        <p id="motion-label" className="font-medium text-zinc-900 dark:text-zinc-100">Animations</p>
        <p className="mt-0.5 text-sm text-zinc-500 dark:text-zinc-400">
          Reduce turns off sliding, fading and smooth scrolling.
          {motion === "system" && ` Your device ${systemReducedMotion ? "asks for reduced motion" : "allows full motion"}.`}
        </p>
      </div>
      <div role="radiogroup" aria-labelledby="motion-label"
        className="inline-flex shrink-0 rounded-lg bg-zinc-100 p-1 dark:bg-zinc-800">
        {MOTION_OPTIONS.map((o) => {
          const selected = motion === o.value;
          return (
            <button
              key={o.value}
              type="button"
              role="radio"
              aria-checked={selected}
              onClick={() => setMotion(o.value)}
              className={`cursor-pointer rounded-md px-3 py-1.5 text-sm font-medium transition ${
                selected
                  ? "bg-white text-zinc-900 shadow-sm dark:bg-zinc-700 dark:text-white"
                  : "text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100"
              }`}
            >
              {o.label}
            </button>
          );
        })}
      </div>
    </div>
  );
}

// ---------- tab ----------

function PreferencesTab() {
  const { hoverExpand, setHoverExpand, sidebarCollapsed, setSidebarCollapsed, resetPreferences } = useSettings();
  const deviceCanHover = window.matchMedia(HOVER_QUERY).matches;

  return (
    <div className="space-y-8">
      <SettingsSection icon={Sun} title="Appearance" description="Colors and theme.">
        <ThemePicker />
      </SettingsSection>

      <SettingsSection icon={PanelLeft} title="Sidebar" description="How the navigation on the left behaves.">
        <SettingRow
          id="sidebar-collapsed"
          title="Collapse the sidebar"
          description="Show only icons to leave more room for tables and forms. The button at the top of the sidebar does the same."
        >
          <Toggle id="sidebar-collapsed" checked={sidebarCollapsed} onChange={setSidebarCollapsed} />
        </SettingRow>
        <SettingRow
          id="hover-expand"
          title="Expand on hover"
          description="While collapsed, open the sidebar for as long as your mouse is over it."
          note={
            !deviceCanHover
              ? "Only available on larger screens with a mouse."
              : !sidebarCollapsed
                ? "Applies when the sidebar is collapsed."
                : undefined
          }
        >
          <Toggle
            id="hover-expand"
            checked={hoverExpand && deviceCanHover}
            onChange={setHoverExpand}
            disabled={!deviceCanHover}
          />
        </SettingRow>
      </SettingsSection>

      <SettingsSection icon={Sparkles} title="Motion" description="Animation and movement on screen.">
        <MotionPicker />
      </SettingsSection>

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-zinc-200 pt-5 dark:border-zinc-800">
        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          Preferences are saved on this device and browser only.
        </p>
        <Button variant="outline" size="lg" onClick={resetPreferences}>
          <RotateCcw className="size-4" /> Reset to defaults
        </Button>
      </div>
    </div>
  );
}

export default PreferencesTab;
