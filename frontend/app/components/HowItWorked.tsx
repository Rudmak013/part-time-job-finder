"use client";
import Link from "next/link";
import type { CompletionItem, SearchResponse } from "@/lib/types";

const SORT_NAMES: Record<string, string> = { title: "title", company: "company", location: "location", posted: "date posted" };

/**
 * "How this search worked": every mandatory feature, with what it did for THIS search.
 * All values come from the same /api/jobs response (plus one word-completion call), so they are live, not examples.
 */
export default function HowItWorked({ data, completions }: { data: SearchResponse; completions: { prefix: string; items: CompletionItem[] } | null }) {
  const p = data.pipeline;
  const misspelled = Object.entries(data.corrections || {});
  const top = data.results[0];
  return (
    <details className="how" open>
      <summary>How this search worked <span className="muted tiny">· {(data.elapsedMicros / 1000).toFixed(1)} ms, every feature on this one query</span></summary>
      <div className="how-grid">
        <div className="how-item">
          <b>1. Regex validation</b>
          <span>The search text <q>{data.query}</q> {p?.queryPassedRegex ? "passed" : "was checked against"} the search-query pattern (letters, digits and a few symbols, 1 to 100 characters). Sign-up uses the same idea for email, password, name and phone.</span>
        </div>
        <div className="how-item">
          <b>2. Spell checking</b>
          <span>
            {misspelled.length === 0
              ? <>Every word ({data.terms.map((t) => `"${t}"`).join(", ")}) is in the vocabulary, so no correction was needed.</>
              : misspelled.map(([w, s]) => (
                  <span key={w}>&quot;{w}&quot; is not in the vocabulary. Closest by edit distance: {s.length ? s.slice(0, 3).map((x) => `${x.word} (${x.distance})`).join(", ") : "none"}. </span>
                ))}
          </span>
        </div>
        <div className="how-item">
          <b>3. Word completion</b>
          <span>
            {completions && completions.items.length > 0
              ? <>Typing &quot;{completions.prefix}&quot; in the search box suggests {completions.items.map((c) => `${c.word} (${c.frequency})`).join(", ")}, most frequent first.</>
              : <>Suggestions appear under the search box as you type, most frequent words first.</>}
          </span>
        </div>
        <div className="how-item">
          <b>4. Inverted index</b>
          <span>
            {p ? <>{p.indexedWords.toLocaleString()} words map to the {p.indexedJobs} jobs. {Object.entries(p.postings).map(([w, n]) => `"${w}" → ${n} job${n === 1 ? "" : "s"}`).join(", ")}
              {". "}{p.matchedBeforeFilters} matched, {p.afterFilters} after filters.</> : "Words are looked up in the index instead of scanning every job."}
          </span>
        </div>
        <div className="how-item">
          <b>5. Frequency count</b>
          <span>Boyer-Moore counted each search word in every matching job ({data.boyerMooreComparisons.toLocaleString()} character comparisons). Each card shows its count, e.g. {top ? Object.entries(top.occurrences).map(([w, n]) => `"${w}" ×${n}`).join(", ") : "none"}.</span>
        </div>
        <div className="how-item">
          <b>6. Page ranking</b>
          <span>
            A max heap ranked the jobs by score = {p?.rankFormula || "2 × keywords matched + total occurrences"}.
            {top && <> Top job: {top.job.title} (score {top.score}).</>}
            {data.sort !== "relevance" && <> Then merge-sorted by {SORT_NAMES[data.sort] || data.sort}.</>}
          </span>
        </div>
        <div className="how-item">
          <b>7. Search frequency</b>
          <span>&quot;{data.query}&quot; has been searched {data.timesSearched} time{data.timesSearched === 1 ? "" : "s"}. The most searched terms are listed under Popular searches.</span>
        </div>
        <div className="how-item">
          <b>8. Regex pattern finding</b>
          <span>Open any job below: its page finds wages, job types, shifts, dates and contact details with regular expressions, and counts your search words on that page.</span>
        </div>
        <div className="how-item">
          <b>9. Crawler and HTML parser</b>
          <span>These jobs were collected by the five site crawlers and turned into job records by the HTML parser. See <Link href="/portals">Hiring status</Link> for each site.</span>
        </div>
      </div>
    </details>
  );
}
