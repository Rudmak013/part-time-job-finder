"use client";
import { useEffect, useRef, useState } from "react";
import { api, qs } from "@/lib/api";
import type { CompletionItem } from "@/lib/types";
import { PinIcon, SearchIcon } from "./Icons";
import { useAuth } from "./AuthProvider";

interface Props {
  what: string;
  where: string;
  cities: string[];
  onWhat: (v: string) => void;
  onWhere: (v: string) => void;
  onSubmit: (what: string, where: string) => void;
}

/**
 * "What" + "Where" search bar. "What" completes the last word typed (AVL frequency tree + min-heap on the server);
 * "Where" offers the cities that have jobs. Either field may be empty, but not both.
 */
export default function SearchBox({ what, where, cities, onWhat, onWhere, onSubmit }: Props) {
  const { user } = useAuth();
  const [items, setItems] = useState<CompletionItem[]>([]);
  const [active, setActive] = useState(-1);
  const [open, setOpen] = useState(false);
  const [hint, setHint] = useState("");
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (timer.current) clearTimeout(timer.current);
    const last = what.split(/\s+/).pop() || "";
    if (!/^[\p{L}\p{N}]{1,40}$/u.test(last) || what.includes('"')) {
      setItems([]);
      return;
    }
    timer.current = setTimeout(async () => {
      try {
        setItems(await api<CompletionItem[]>(`/api/search/suggestions?${qs({ q: what, k: 8 })}`));
        setActive(-1);
      } catch {
        setItems([]);
      }
    }, 150);
  }, [what]);

  const submit = (w: string) => {
    if (!w.trim() && !where.trim()) {
      setHint("Enter a job title or keyword, or a city.");
      return;
    }
    setHint("");
    setOpen(false);
    onSubmit(w.trim(), where.trim());
  };

  const pick = (word: string) => {
    const parts = what.split(/\s+/);
    parts[parts.length - 1] = word;
    const next = parts.join(" ");
    onWhat(next);
    submit(next);
  };

  return (
    <form className="searchbar" onSubmit={(e) => { e.preventDefault(); submit(what); }} role="search">
      <div className="field">
        <SearchIcon />
        <input
          aria-label="What: job title, keywords"
          placeholder="Job title, keywords, or company"
          value={what}
          maxLength={100}
          onChange={(e) => { onWhat(e.target.value); setOpen(true); setHint(""); }}
          onFocus={() => setOpen(true)}
          onBlur={() => setTimeout(() => setOpen(false), 150)}
          onKeyDown={(e) => {
            if (e.key === "ArrowDown") { e.preventDefault(); setActive((a) => Math.min(a + 1, items.length - 1)); }
            else if (e.key === "ArrowUp") { e.preventDefault(); setActive((a) => Math.max(a - 1, -1)); }
            else if (e.key === "Enter" && open && active >= 0 && items[active]) { e.preventDefault(); pick(items[active].word); }
            else if (e.key === "Escape") setOpen(false);
          }}
        />
        {open && items.length > 0 && (
          <ul className="suggest" role="listbox">
            {items.map((it, i) => (
              <li key={it.word} role="option" aria-selected={i === active} className={i === active ? "on" : ""}
                  onMouseDown={(e) => { e.preventDefault(); pick(it.word); }}>
                <span>{it.word}</span>{user?.role === "ADMIN" && <span className="tiny muted">{it.frequency}×</span>}
              </li>
            ))}
          </ul>
        )}
      </div>
      <div className="field">
        <PinIcon />
        <input aria-label="Where: city" placeholder="City in Ontario" list="city-options" value={where} maxLength={60}
               onChange={(e) => { onWhere(e.target.value); setHint(""); }} />
        <datalist id="city-options">{cities.map((c) => <option key={c} value={c} />)}</datalist>
      </div>
      <button className="btn">Find jobs</button>
      {hint && <div className="search-hint" role="alert">{hint}</div>}
    </form>
  );
}
