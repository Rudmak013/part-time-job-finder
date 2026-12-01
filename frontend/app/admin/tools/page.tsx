"use client";
import { useEffect, useState } from "react";
import { api, qs } from "@/lib/api";
import type { FrequencyResult, WordCount } from "@/lib/types";
import ErrorBox from "@/components/ErrorBox";
import { patternLabel } from "@/lib/labels";

interface Stats { jobs: number; indexedWords: number; spellVocabulary: number; completionVocabulary: number; completionTreeBalanced: boolean; indexBuildMillis: number; topWords: WordCount[] }
interface SpellResult { word: string; correct: boolean; suggestions: { word: string; distance: number }[] }

const TYPES = ["email", "phone", "postal", "url", "date", "name", "password", "search"];

export default function AdminToolsPage() {
  const [stats, setStats] = useState<Stats | null>(null);
  const [url, setUrl] = useState("");
  const [word, setWord] = useState("");
  const [freq, setFreq] = useState<FrequencyResult[] | null>(null);
  const [spellText, setSpellText] = useState("");
  const [spell, setSpell] = useState<SpellResult[] | null>(null);
  const [vType, setVType] = useState("email");
  const [vValue, setVValue] = useState("");
  const [valid, setValid] = useState<Record<string, unknown> | null>(null);
  const [text, setText] = useState("Crew member, $17.60/hour, part-time evenings. Call 519-555-0199 or email jobs@store.ca by 2026-12-15.");
  const [found, setFound] = useState<Record<string, unknown> | null>(null);
  const [error, setError] = useState<unknown>(null);

  useEffect(() => { api<Stats>("/api/stats/dataset?top=20").then(setStats).catch(setError); }, []);

  const run = (fn: () => Promise<void>) => async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try { await fn(); } catch (err) { setError(err); }
  };

  return (
    <div className="stack">
      <div className="page-head"><div><h1>Algorithm tools</h1><p className="muted">Run each feature by hand on any input. The customer site uses the same server code; see Features &amp; code for where.</p></div></div>
      <ErrorBox error={error} />
      <div className="grid2">
        <form className="card" onSubmit={run(async () => setFreq(await api<FrequencyResult[]>(`/api/jobs/frequency?${qs({ url, word, top: 10 })}`)))}>
          <h3>Word frequency in a job URL</h3>
          <input placeholder="https://apply.starbucks.com/careers/job/..." value={url} onChange={(e) => setUrl(e.target.value)} required />
          <input placeholder="Word (optional)" value={word} onChange={(e) => setWord(e.target.value)} />
          <button className="btn small">Count</button>
          {freq?.map((f) => (
            <div key={f.jobId} className="tiny">
              <b>{f.title}</b> ({f.company}){f.word && <>: &quot;{f.word}&quot; {f.wholeWordCount}× (Boyer-Moore {f.boyerMooreComparisons} vs naive {f.naiveComparisons} comparisons)</>}
              <div className="muted">{f.topWords.map((w) => `${w.word} ${w.count}`).join(", ")}</div>
            </div>
          ))}
        </form>
        <form className="card" onSubmit={run(async () => setSpell(await api<SpellResult[]>(`/api/search/spellcheck?${qs({ q: spellText })}`)))}>
          <h3>Spell check</h3>
          <input placeholder="e.g. managr cashere" value={spellText} onChange={(e) => setSpellText(e.target.value)} required />
          <button className="btn small">Check</button>
          {spell?.map((s) => (
            <div key={s.word} className="tiny">{s.word}: {s.correct ? <span className="ok">in vocabulary</span> : s.suggestions.length ? s.suggestions.map((x) => `${x.word} (${x.distance})`).join(", ") : "no close words"}</div>
          ))}
        </form>
        <form className="card" onSubmit={run(async () => setValid(await api(`/api/regex/validate`, { method: "POST", body: JSON.stringify({ type: vType, value: vValue }) })))}>
          <h3>Validate input (regex)</h3>
          <div className="row">
            <select value={vType} onChange={(e) => setVType(e.target.value)}>{TYPES.map((t) => <option key={t}>{t}</option>)}</select>
            <input type={vType === "password" ? "password" : "text"} value={vValue} onChange={(e) => setVValue(e.target.value)} placeholder="Value to check" />
          </div>
          <button className="btn small">Validate</button>
          {valid && <p className={valid.valid ? "ok" : "error"}>{valid.valid ? "Valid" : "Not valid"}{Array.isArray(valid.problems) && valid.problems.length > 0 && `: needs ${(valid.problems as string[]).join(", ")}`}</p>}
        </form>
        <form className="card" onSubmit={run(async () => setFound(await api(`/api/regex/extract`, { method: "POST", body: JSON.stringify({ text }) })))}>
          <h3>Find patterns in text (regex)</h3>
          <textarea value={text} onChange={(e) => setText(e.target.value)} maxLength={20000} />
          <button className="btn small">Find</button>
          {found && <dl>{Object.entries(found).filter(([, v]) => Array.isArray(v) && v.length).map(([k, v]) => <div key={k}><dt>{patternLabel(k)}</dt><dd>{(v as string[]).join(", ")}</dd></div>)}</dl>}
        </form>
      </div>
      {stats && (
        <div className="card">
          <h3>Dataset</h3>
          <p className="tiny">{stats.jobs} jobs · {stats.indexedWords} words in the inverted index · spell vocabulary {stats.spellVocabulary} · completion vocabulary {stats.completionVocabulary} (AVL balanced: {String(stats.completionTreeBalanced)}) · index built in {stats.indexBuildMillis} ms</p>
          <p className="tiny muted">Most frequent words across all postings (hash table + heap sort):</p>
          <ul className="plain cols">{stats.topWords.map((w) => <li key={w.word}>{w.word} <span className="muted">{w.count}</span></li>)}</ul>
        </div>
      )}
    </div>
  );
}
