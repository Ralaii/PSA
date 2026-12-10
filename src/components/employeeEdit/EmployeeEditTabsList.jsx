import { useEffect, useRef, useState } from "react";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { EDIT_SECTIONS } from "@/config/employee/employeeEditSections";

function TabDot({ tone }) {
  if (!tone) return null;
  return (
    <span
      aria-hidden="true"
      className={`ml-1.5 inline-block size-1.5 rounded-full ${tone === "error" ? "bg-destructive" : "bg-amber-500"}`}
    />
  );
}

// True once the bar has stuck under the toolbar. The marker sits right where the bar would be
// without sticking: while it's not stuck they line up; once it sticks the marker scrolls above it.
function useStuck() {
  const markerRef = useRef(null);
  const barRef = useRef(null);
  const [stuck, setStuck] = useState(false);

  useEffect(() => {
    const update = () => {
      const marker = markerRef.current;
      const bar = barRef.current;
      if (!marker || !bar) return;
      setStuck(marker.getBoundingClientRect().top < bar.getBoundingClientRect().top - 0.5);
    };
    update();
    // capture: true so it hears whichever element does the scrolling
    document.addEventListener("scroll", update, { capture: true, passive: true });
    window.addEventListener("resize", update);
    return () => {
      document.removeEventListener("scroll", update, { capture: true });
      window.removeEventListener("resize", update);
    };
  }, []);

  return { markerRef, barRef, stuck };
}

function EmployeeEditTabsList({ value, onChange, getTone, sections = EDIT_SECTIONS }) {
  const { markerRef, barRef, stuck } = useStuck();

  return (
    <>
    <div ref={markerRef} aria-hidden="true" />
    <nav
      ref={barRef}
      aria-label="Employee sections"
      className={`sticky overflow-x-auto no-scrollbar top-11 z-10 -mx-3 h-12 border-b transition-colors sm:top-8 sm:-mx-6 ${
        stuck
          ? "border-zinc-200/60 bg-zinc-100 dark:border-zinc-800/60 dark:bg-zinc-900"
          : "border-zinc-200 dark:border-zinc-800"
      }`}
    >
      <div className="px-3 sm:px-6">
        <Tabs value={value} onValueChange={onChange}>
          <TabsList variant="line">
            {sections.map((s) => (
              <TabsTrigger key={s.value} value={s.value}>
                {s.label}
                <TabDot tone={getTone(s.value)} />
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      </div>
    </nav>
    </>
  );
}

export default EmployeeEditTabsList;