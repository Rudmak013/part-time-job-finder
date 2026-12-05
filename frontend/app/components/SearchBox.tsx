"use client";
import { useEffect, useRef, useState } from "react";
import { api, qs } from "@/lib/api";
import type { CompletionItem } from "@/lib/types";
import { PinIcon, SearchIcon } from "./Icons";
import { useAuth } from "./AuthProvider";

interface Props {
  value: string;
  cities: string[];
  onChange: (v: string) => void;
  onSubmit: (what: string, city: string) => void;
}

const escape = (s: string) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

/**
 * Splits one search text into job keywords and a city: "cashier in Windsor" -> ("cashier", "Windsor").
 * A city is any city that has jobs, matched as whole words, case-insensitive; the longest name wins,
 * so "Niagara Falls" is found before "Niagara". A leading "in", "near" or "at" and commas are removed.
 */
export function splitCity(text: string, cities: string[]): { what: string; city: string } {
  const byLength = [...cities].sort((a, b) => b.length - a.length);
  for (const c of byLength) {
    const re = new RegExp(`(^|[\\s,])(?:(?:in|near|at)\\s+)?${escape(c)}(?=$|[\\s,])`, "i");
    if (re.test(text)) {
      const what = text.replace(re, " ").replace(/[\s,]+/g, " ").trim();
      return { what, city: c };
    }
  }
  return { what: text.trim(), city: "" };
}

/**
 * One search box for job title, keywords, company and city. Typing completes the last word
 * (AVL frequency tree + min-heap on the server) and offers matching cities; the × button clears the box.
 */
export default function SearchBox({ value, cities, onChange, onSubmit }: Props) {
  const { user } = useAuth();
  const [items, setItems] = useState<CompletionItem[]>([]);
  const [active, setActive] = useState(-1);
  const [open, setOpen] = useState(false);
  const [hint, setHint] = useState("");
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const input = useRef<HTMLInputElement>(null);

  const last = value.split(/\s+/).pop() || "";
  const cityMatches = last.length >= 2 && !value.includes('"')
    ? cities.filter((c) => c.toLowerCase().startsWith(last.toLowerCase()) && c.toLowerCase() !== last.toLowerCase()).slice(0, 3)
    : [];
  const options: { word: string; city: boolean; frequency?: number }[] = [
    ...cityMatches.map((c) => ({ word: c, city: true })),
    ...items.filter((it) => !cityMatches.some((c) => c.toLowerCase() === it.word.toLowerCase()))
      .map((it) => ({ word: it.word, city: false, frequency: it.frequency })),
  ];

  useEffect(() => {
    if (timer.current) clearTimeout(timer.current);
    if (!/^[\p{L}\p{N}]{1,40}$/u.test(last) || value.includes('"')) {
      setItems([]);
      return;
    }
    timer.current = setTimeout(async () => {
      try {
        setItems(await api<CompletionItem[]>(`/api/search/suggestions?${qs({ q: value, k: 6 })}`));
        setActive(-1);
      } catch {
        setItems([]);
      }
    }, 150);
  }, [value, last]);

  const submit = (text: string) => {
    if (!text.trim()) {
      setHint("Enter a job title, keyword, company or city.");
      return;
    }
    setHint("");
    setOpen(false);
    const { what, city } = splitCity(text, cities);
    onSubmit(what, city);
  };

  const pick = (word: string, city: boolean) => {
    const parts = value.split(/\s+/);
    parts[parts.length - 1] = city && parts.length > 1 && !/^(in|near|at)$/i.test(parts[parts.length - 2]) ? `in ${word}` : word;
    const next = parts.join(" ");
    onChange(next);
    submit(next);
  };

  const clear = () => {
    onChange("");
    setItems([]);
    setHint("");
    input.current?.focus();
  };

  return (
    <form className="searchbar" onSubmit={(e) => { e.preventDefault(); submit(value); }} role="search">
      <div className="field">
        <SearchIcon />
        <input
          ref={input}
          aria-label="Search jobs: job title, keywords, company or city"
          placeholder="Job title, keyword, company or city (e.g. cashier in Windsor)"
          value={value}
          maxLength={120}
          onChange={(e) => { onChange(e.target.value); setOpen(true); setHint(""); }}
          onFocus={() => setOpen(true)}
          onBlur={() => setTimeout(() => setOpen(false), 150)}
          onKeyDown={(e) => {
            if (e.key === "ArrowDown") { e.preventDefault(); setActive((a) => Math.min(a + 1, options.length - 1)); }
            else if (e.key === "ArrowUp") { e.preventDefault(); setActive((a) => Math.max(a - 1, -1)); }
            else if (e.key === "Enter" && open && active >= 0 && options[active]) { e.preventDefault(); pick(options[active].word, options[active].city); }
            else if (e.key === "Escape") setOpen(false);
          }}
        />
        {value && (
          <button type="button" className="clear-btn" aria-label="Clear search" title="Clear" onClick={clear}>×</button>
        )}
        {open && options.length > 0 && (
          <ul className="suggest" role="listbox">
            {options.map((it, i) => (
              <li key={(it.city ? "c:" : "w:") + it.word} role="option" aria-selected={i === active} className={i === active ? "on" : ""}
                  onMouseDown={(e) => { e.preventDefault(); pick(it.word, it.city); }}>
                <span className="row" style={{ gap: ".4rem" }}>{it.city && <PinIcon />}{it.word}</span>
                {it.city ? <span className="tiny muted">city</span>
                  : user?.role === "ADMIN" && <span className="tiny muted">{it.frequency}×</span>}
              </li>
            ))}
          </ul>
        )}
      </div>
      <button className="btn">Find jobs</button>
      {hint && <div className="search-hint" role="alert">{hint}</div>}
    </form>
  );
}
