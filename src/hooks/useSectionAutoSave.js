import { useEffect, useRef, useState } from "react";
import { useWatch } from "react-hook-form";
import { useDebounced } from "./useDebounced";

export function useSectionAutoSave({ control, name, save, enabled = true, delay = 800 }) {
  const value = useWatch({ control, name });
  const debounced = useDebounced(value, delay);
  const key = JSON.stringify(debounced ?? null);
  const [error, setError] = useState(null);

  const lastSaved = useRef(null);
  const [status, setStatus] = useState("idle");

  useEffect(() => {
    if (!enabled) return;

    if (lastSaved.current === null) {
      lastSaved.current = key;
      return;
    }
    if (key === lastSaved.current) return;

    const previous = lastSaved.current;
    lastSaved.current = key;
    setStatus("saving");
    
    setError(null);
    save(debounced)
      .then(() => setStatus("saved"))
      .catch((e) => {
        lastSaved.current = previous;
        setStatus("error");
        setError(e.message);
      });
    // keyed on the saved value (key), not on save/debounced, which change identity every render
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, enabled]);

  

  return { status, error };
}