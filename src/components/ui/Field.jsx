import { useState } from "react";
import { Check, Copy } from "lucide-react";

function CopyButton({ text, label }) {
  const [copied, setCopied] = useState(false);

  const copy = async () => {
    await navigator.clipboard.writeText(text);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <button
      type="button"
      onClick={copy}
      aria-label={copied ? `${label} copied` : `Copy ${label}`}
      title={copied ? "Copied" : "Copy"}
      className="cursor-pointer rounded p-1 text-zinc-400 transition-colors hover:bg-zinc-100 hover:text-zinc-700 dark:hover:bg-zinc-800 dark:hover:text-zinc-200"
    >
      {copied ? <Check className="size-4 text-emerald-600" /> : <Copy className="size-4" />}
    </button>
  );
}

function FieldValue({ text, href }) {
  if (!text) return <span className="text-zinc-400 dark:text-zinc-500">—</span>;
  if (!href) return text;
  return (
    <a href={href} className="text-blue-600 hover:underline dark:text-blue-400">
      {text}
    </a>
  );
}

export default function Field({ label, value, href, mono, copyable }) {
  const text = value || "";

  return (
    <div className="flex items-start justify-between gap-3 border-b border-zinc-100 pb-3 dark:border-zinc-800">
      <div className="min-w-0">
        <dt className="text-xs text-zinc-500 dark:text-zinc-400">{label}</dt>
        <dd
          className={`mt-1 truncate text-sm font-medium text-zinc-900 dark:text-zinc-100 ${
            mono ? "font-mono" : ""
          }`}
        >
          <FieldValue text={text} href={href} />
        </dd>
      </div>
      {copyable && text && <CopyButton text={text} label={label} />}
    </div>
  );
}
