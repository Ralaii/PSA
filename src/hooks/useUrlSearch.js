import { useEffect, useState } from "react";
import { DEBOUNCE } from "@/config/debounce";

/**
 * A page search kept in the URL (?q=), so it survives opening a row and coming back.
 * Returns the box's text right away; the URL (and so the query) follows after a pause.
 * If the URL changes some other way (sidebar link, Back), the box follows it.
 */
export function useUrlSearch(value, setValue, delay = DEBOUNCE.search) {
  const [text, setText] = useState(value);
  const [seen, setSeen] = useState(value); // last URL value this hook saw
  const [sent, setSent] = useState(value); // last value this hook wrote to the URL

  if (value !== seen) {
    setSeen(value);
    if (value !== sent) {
      setText(value);
      setSent(value);
    }
  }

  useEffect(() => {
    if (text === value) return;
    const t = setTimeout(() => {
      setSent(text);
      setValue(text);
    }, delay);
    return () => clearTimeout(t);
  }, [text, value, setValue, delay]);

  return [text, setText];
}
