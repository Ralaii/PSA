import { useCallback, useEffect, useState } from "react";
import { SCROLL_OFFSET, sectionDomId } from "@/config/employee/employeeEditSections";

/**
 * Tracks which section is currently under the sticky bars and lets a tab
 * smooth-scroll to a section.
 *
 * `values` must be a stable array (module constant), not created each render.
 */
export function useScrollSpy(values, offset = SCROLL_OFFSET) {
  const [active, setActive] = useState(values[0]);

  useEffect(() => {
    const update = () => {
      const top = (v) => document.getElementById(sectionDomId(v))?.getBoundingClientRect();

      // last section whose top has passed under the sticky bars
      let current = values[0];
      for (const v of values) {
        const rect = top(v);
        if (rect && rect.top <= offset + 8) current = v;
      }

      // short last section can never reach the top: activate it at the bottom
      const firstRect = top(values[0]);
      const lastRect = top(values[values.length - 1]);
      const scrolled = firstRect && firstRect.top < offset;
      if (scrolled && lastRect && lastRect.bottom <= window.innerHeight + 2) {
        current = values[values.length - 1];
      }
      setActive(current);
    };

    update();
    // capture: true so it works whichever element is the scroll container
    document.addEventListener("scroll", update, { capture: true, passive: true });
    window.addEventListener("resize", update);
    return () => {
      document.removeEventListener("scroll", update, { capture: true });
      window.removeEventListener("resize", update);
    };
  }, [values, offset]);

  const scrollTo = useCallback((value) => {
    setActive(value);
    const reduce =
      document.documentElement.classList.contains("reduce-motion") ||
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    document
      .getElementById(sectionDomId(value))
      ?.scrollIntoView({ behavior: reduce ? "auto" : "smooth", block: "start" });
  }, []);

  return { active, scrollTo };
}