"use client";
import type { CompletionItem, SearchResponse } from "@/lib/types";

/** Compact live numbers from each feature for this one search. All values come from the /api/jobs response. */
export default function HowItWorked({ data, completions }: { data: SearchResponse; completions: { prefix: string; items: CompletionItem[] } | null }) {
  const p = data.pipeline;
  const misspelled = Object.entries(data.corrections || {});
  const top = data.results[0];
  const totalCount = data.results.reduce((a, h) => a + h.totalOccurrences, 0);

  const stats: { label: string; value: string; note?: string }[] = [
    { label: "Page ranking", value: top ? `Score ${top.score}` : "–", note: top ? "top job" : undefined },
    { label: "Frequency count", value: `${totalCount}×`, note: `${data.boyerMooreComparisons.toLocaleString()} comparisons` },
    { label: "Inverted index", value: `${p?.matchedBeforeFilters ?? data.total} jobs`, note: p ? `${p.indexedWords} words indexed` : undefined },
    { label: "Search frequency", value: `${data.timesSearched}×`, note: "searched" },
    { label: "Spell check", value: misspelled.length === 0 ? "OK" : misspelled[0][1][0]?.word ?? "–", note: misspelled.length === 0 ? "no typos" : "suggested" },
    { label: "Word completion", value: completions?.items[0]?.word ?? "–", note: completions ? `for "${completions.prefix}"` : undefined },
    { label: "Regex check", value: p?.queryPassedRegex ? "Valid" : "–", note: "search text" },
    { label: "Time", value: `${(data.elapsedMicros / 1000).toFixed(1)} ms` },
  ];

  return (
    <div className="how-stats" aria-label="Feature results for this search">
      {stats.map((s) => (
        <div key={s.label} className="how-stat">
          <span className="how-label">{s.label}</span>
          <b className="how-value">{s.value}</b>
          {s.note && <span className="how-note">{s.note}</span>}
        </div>
      ))}
    </div>
  );
}
