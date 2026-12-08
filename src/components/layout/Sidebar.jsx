import { useEffect, useRef, useState } from "react";
import { GoSidebarCollapse, GoSidebarExpand } from "react-icons/go";
import PsaLogo from "../../assets/imgs/PsaLogo.webp";
import record_track from "../../assets/imgs/record-track.png";
import SidebarLinks from "../sidebar/SidebarLinks";
import { useSettings } from "../../context/SettingContext";

// Hover-expand only on devices that can hover and are wider than a phone
const HOVER_QUERY = "(hover: hover) and (min-width: 768px)";
// How long the pointer must rest on the collapsed sidebar before it expands
const HOVER_EXPAND_DELAY_MS = 1000;

function Sidebar({ role, collapsed, setCollapsed, mobileOpen, onCloseMobile }) {
  const { hoverExpand } = useSettings();
  const [hovered, setHovered] = useState(false);
  const hoverTimer = useRef(null);

  const canHoverExpand = () =>
    hoverExpand && window.matchMedia(HOVER_QUERY).matches;

  const cancelHover = () => {
    clearTimeout(hoverTimer.current);
    hoverTimer.current = null;
    setHovered(false);
  };

  const scheduleHover = () => {
    if (!canHoverExpand()) return;
    clearTimeout(hoverTimer.current);
    hoverTimer.current = setTimeout(() => setHovered(true), HOVER_EXPAND_DELAY_MS);
  };

  useEffect(() => () => clearTimeout(hoverTimer.current), []);

  // The phone drawer is always full width, whatever the desktop state is
  const rail = collapsed && !mobileOpen;
  const peeking = hoverExpand && hovered; // ignore a leftover hover once the setting is off
  const expanded = !rail || peeking;

  const handleToggle = () => {
    if (mobileOpen) onCloseMobile(); // inside the drawer, the button closes it
    else setCollapsed((prev) => !prev);
    cancelHover();
  };

  return (
    <>
      <div
        className={`hidden h-screen shrink-0 transition-[width] duration-300 ease-in-out md:block ${
          collapsed ? "w-20" : "w-64"
        }`}
      />

      <aside
        onMouseEnter={scheduleHover}
        onMouseLeave={cancelHover}
        className={`fixed inset-y-0 left-0 z-40 flex w-64 flex-col overflow-hidden border-r border-zinc-300 bg-zinc-200 p-3 transition-[width,box-shadow,transform] duration-300 ease-in-out md:translate-x-0 dark:border-zinc-700 dark:bg-zinc-900 ${
          expanded ? "md:w-64" : "md:w-20"
        } ${mobileOpen ? "translate-x-0 shadow-xl" : "-translate-x-full"} ${
          rail && peeking ? "shadow-xl" : ""
        }`}
      >
        <div className="relative mb-6 flex items-center">
          <button
            onClick={handleToggle}
            aria-label={rail ? "Expand sidebar" : "Collapse sidebar"}
            className="ml-[10px] shrink-0 cursor-pointer rounded-lg p-2 text-xl text-zinc-900 transition hover:bg-zinc-100 dark:text-zinc-100 dark:hover:bg-zinc-800"
          >
            {rail ? <GoSidebarExpand /> : <GoSidebarCollapse />}
          </button>

          <img
            src={record_track}
            alt="Record Track Logo"
            className={`absolute right-2 h-10 w-auto shrink-0 transition-opacity duration-200 bg-zinc-300 rounded-full ${
              expanded ? "opacity-100" : "pointer-events-none opacity-0"
            }`}
          />
        </div>

        <SidebarLinks
          role={role}
          collapsed={!expanded}
          onNavigate={onCloseMobile}
        />
      </aside>
    </>
  );
}

export default Sidebar;