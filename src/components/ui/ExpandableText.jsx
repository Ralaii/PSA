import { useLayoutEffect, useRef, useState } from "react";

function ExpandableText({ text, lines = 3 }) {
  const ref = useRef(null);
  const [expanded, setExpanded] = useState(false);
  const [overflows, setOverflows] = useState(false);

  useLayoutEffect(() => {
    const el = ref.current;
    if (!el || expanded) return;

    const check = () => setOverflows(el.scrollHeight > el.clientHeight + 1);
    check();

    const observer = new ResizeObserver(check);
    observer.observe(el);
    return () => observer.disconnect();
  }, [text, expanded, lines]);

  return (
    <>
      <p
        ref={ref}
        className="mt-1 whitespace-pre-line break-words text-sm text-zinc-900 dark:text-zinc-100"
        style={expanded ? undefined : { display: "-webkit-box", WebkitBoxOrient: "vertical", WebkitLineClamp: lines, overflow: "hidden" }}
      >
        {text}
      </p>

      {overflows && (
        <button
          type="button"
          onClick={() => setExpanded((v) => !v)}
          aria-expanded={expanded}
          className="mt-1 cursor-pointer text-sm font-medium text-blue-600 hover:underline dark:text-blue-400"
        >
          {expanded ? "See less" : "See more"}
        </button>
      )}
    </>
  );
}

export default ExpandableText;