"use client";
import { use, useEffect, useState } from "react";
import Link from "next/link";
import { api, qs } from "@/lib/api";
import type { FrequencyResult } from "@/lib/types";
import JobDetail from "@/components/JobDetail";
import ErrorBox from "@/components/ErrorBox";
import { patternLabel } from "@/lib/labels";
import { useAuth } from "@/components/AuthProvider";

export default function JobPage({ params, searchParams }: { params: Promise<{ id: string }>; searchParams: Promise<{ q?: string }> }) {
  const { id } = use(params);
  const { q } = use(searchParams);
  const searchWords = (q || "").toLowerCase().split(/\s+/).filter((w) => /^[\p{L}\p{N}]{2,40}$/u.test(w)).slice(0, 5);
  const [counts, setCounts] = useState<FrequencyResult[]>([]);
  const [freq, setFreq] = useState<FrequencyResult | null>(null);
  const [word, setWord] = useState("");
  const [patterns, setPatterns] = useState<Record<string, unknown> | null>(null);
  const [error, setError] = useState<unknown>(null);
  const { user } = useAuth();
  // Page analysis (word counts, Boyer-Moore comparisons, regex patterns) is shown to admins only
  const isAdmin = user?.role === "ADMIN";

  useEffect(() => {
    if (!isAdmin) return;
    api<FrequencyResult>(`/api/jobs/${id}/frequency?top=10`).then(setFreq).catch(() => {});
    api<Record<string, unknown>>(`/api/jobs/${id}/patterns`).then(setPatterns).catch(() => {});
    // Frequency count of each search word on this page (Boyer-Moore), so the search and this page are connected.
    Promise.all(searchWords.map((w) => api<FrequencyResult>(`/api/jobs/${id}/frequency?${qs({ word: w, top: 1 })}`)))
      .then(setCounts).catch(() => setCounts([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id, q, isAdmin]);

  const count = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try { setFreq(await api<FrequencyResult>(`/api/jobs/${id}/frequency?${qs({ word, top: 10 })}`)); }
    catch (err) { setError(err); }
  };

  const foundPatterns = patterns
    ? Object.entries(patterns).filter(([, v]) => (Array.isArray(v) ? v.length > 0 : v != null))
    : [];

  return (
    <div className="job-page stack">
      <Link href={q ? `/search?q=${encodeURIComponent(q)}` : "/search"} className="tiny">← Back to search results</Link>
      <div className="jd-card"><JobDetail id={id} variant="page" /></div>

      {isAdmin && freq && (
        <details className="card admin-only" open>
          <summary>Admin view · page analysis: word frequency and patterns</summary>
          {counts.length > 0 && (
            <div className="notice" style={{ marginTop: ".8rem" }}>
              <b>Your search words on this page:</b>{" "}
              {counts.map((c) => `"${c.word}" ${c.wholeWordCount}×`).join(", ")}
              <span className="tiny muted"> (Boyer-Moore {counts.reduce((a, c) => a + c.boyerMooreComparisons, 0)} comparisons, naive scan {counts.reduce((a, c) => a + c.naiveComparisons, 0)})</span>
            </div>
          )}
          <div className="grid2" style={{ marginTop: ".8rem" }}>
            <div className="stack">
              <h3>Word frequency on this page</h3>
              <form onSubmit={count} className="row" style={{ flexWrap: "nowrap" }}>
                <input placeholder="Word to count, e.g. shift" value={word} onChange={(e) => setWord(e.target.value)} maxLength={40} />
                <button className="btn small">Count</button>
              </form>
              <ErrorBox error={error} />
              {freq.word && (
                <p style={{ margin: 0 }}>
                  <b>{freq.word}</b>: {freq.wholeWordCount} as a whole word, {freq.substringCount} inside any word.<br />
                  <span className="tiny muted">Boyer-Moore used {freq.boyerMooreComparisons} comparisons, the naive scan {freq.naiveComparisons}.</span>
                </p>
              )}
              <p className="tiny muted" style={{ margin: 0 }}>{freq.totalWords} words, {freq.distinctWords} distinct (stop words left out). Most frequent:</p>
              <ul className="plain cols">{freq.topWords.map((w) => <li key={w.word}>{w.word} <span className="muted">{w.count}</span></li>)}</ul>
            </div>
            <div className="stack">
              <h3>Patterns found (regex)</h3>
              {foundPatterns.length === 0 ? <p className="muted" style={{ margin: 0 }}>No wages, phone numbers, emails or other patterns in this posting.</p> : (
                <dl>
                  {foundPatterns.map(([k, v]) => (
                    <div key={k}><dt>{patternLabel(k)}</dt><dd>{Array.isArray(v) ? v.join(", ") : String(v)}</dd></div>
                  ))}
                </dl>
              )}
            </div>
          </div>
        </details>
      )}
    </div>
  );
}
