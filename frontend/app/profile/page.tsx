"use client";
import { useEffect, useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api";
import type { Preferences, Recommendation, SearchHistoryEntry } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import JobCard from "@/components/JobCard";
import ErrorBox from "@/components/ErrorBox";
import LoginNeeded from "@/components/LoginNeeded";

interface Filters { companies: Record<string, number>; cities: Record<string, number>; categories: Record<string, number>; jobTypes: Record<string, number> }

const EMPTY: Preferences = { city: "", jobTypes: [], categories: [], companies: [], keywords: [] };

export default function ProfilePage() {
  const { user, ready, refresh } = useAuth();
  const [prefs, setPrefs] = useState<Preferences>(EMPTY);
  const [keywords, setKeywords] = useState("");
  const [filters, setFilters] = useState<Filters | null>(null);
  const [recs, setRecs] = useState<Recommendation[] | null>(null);
  const [history, setHistory] = useState<SearchHistoryEntry[]>([]);
  const [saved, setSaved] = useState(false);
  const [error, setError] = useState<unknown>(null);

  const loadRecs = () => api<Recommendation[]>("/api/users/me/recommendations?k=10").then(setRecs).catch(setError);

  useEffect(() => {
    if (!user) return;
    const p = { ...EMPTY, ...(user.preferences || {}) };
    setPrefs(p);
    setKeywords(p.keywords.join(", "));
    api<Filters>("/api/meta/filters").then(setFilters).catch(setError);
    api<SearchHistoryEntry[]>("/api/search/history").then(setHistory).catch(() => {});
    loadRecs();
  }, [user]);

  if (ready && !user) return <LoginNeeded what="get recommendations" />;

  const toggle = (k: "jobTypes" | "categories" | "companies", v: string) =>
    setPrefs((p) => ({ ...p, [k]: p[k].includes(v) ? p[k].filter((x) => x !== v) : [...p[k], v] }));

  const save = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSaved(false);
    try {
      const body = { ...prefs, keywords: keywords.split(",").map((s) => s.trim()).filter(Boolean),
        minHourlyWage: prefs.minHourlyWage ? Number(prefs.minHourlyWage) : undefined };
      await api("/api/users/me/preferences", { method: "PUT", body: JSON.stringify(body) });
      await refresh();
      setSaved(true);
      loadRecs();
    } catch (err) { setError(err); }
  };

  const clearHistory = async () => {
    await api("/api/search/history", { method: "DELETE" }).catch(setError);
    setHistory([]);
  };

  const checks = (k: "jobTypes" | "categories" | "companies", values?: Record<string, number>) => (
    <div className="checks">
      {values && Object.keys(values).filter((v) => v !== "Not specified").map((v) => (
        <label key={v} className="check"><input type="checkbox" checked={prefs[k].includes(v)} onChange={() => toggle(k, v)} />{v}</label>
      ))}
    </div>
  );

  return (
    <div className="grid2 wide-left">
      <section className="stack">
        <div className="page-head"><div><h1>Recommended for you</h1><p className="muted">Based on your preferences and past searches.</p></div></div>
        <ErrorBox error={error} />
        {recs?.length === 0 && (
          <div className="empty">
            {prefs.city
              ? `No jobs in ${prefs.city} match your preferences right now. Try fewer filters or another city.`
              : "Set some preferences on the right to get recommendations."}
          </div>
        )}
        <div className="job-grid">
        {recs?.map((r) => (
          <JobCard key={r.job.id} job={r.job}>
            <div className="score">{user?.role === "ADMIN" ? `Match ${r.score}: ` : "Why: "}{r.reasons.join(" · ")}</div>
          </JobCard>
        ))}
        </div>
      </section>
      <aside className="stack">
        <form className="card" onSubmit={save}>
          <h3>Your preferences</h3>
          <label>City
            <select value={prefs.city || ""} onChange={(e) => setPrefs({ ...prefs, city: e.target.value })}>
              <option value="">Any</option>
              {filters && Object.keys(filters.cities).map((c) => <option key={c}>{c}</option>)}
            </select>
          </label>
          <label>Keywords (comma separated)<input value={keywords} onChange={(e) => setKeywords(e.target.value)} placeholder="barista, cashier" /></label>
          <label>Minimum hourly wage<input type="number" min={0} max={200} step="0.25" value={prefs.minHourlyWage ?? ""} onChange={(e) => setPrefs({ ...prefs, minHourlyWage: e.target.value ? Number(e.target.value) : undefined })} /></label>
          <p className="section-title">Job types</p>{checks("jobTypes", filters?.jobTypes)}
          <p className="section-title">Companies</p>{checks("companies", filters?.companies)}
          <p className="section-title">Categories</p>{checks("categories", filters?.categories)}
          <button className="btn">Save preferences</button>
          {saved && <span className="ok"> Saved.</span>}
        </form>
        <div className="card">
          <h3>Your searches</h3>
          {history.length === 0 ? <p className="muted tiny">No searches yet.</p> : (
            <>
              <ul className="plain">{history.slice(0, 15).map((h) => (
                <li key={h.id}><Link href={`/search?q=${encodeURIComponent(h.displayQuery)}`}>{h.displayQuery}</Link> <span className="tiny muted">{h.count}×</span></li>
              ))}</ul>
              <button className="link-btn tiny" onClick={clearHistory}>Clear history</button>
            </>
          )}
        </div>
      </aside>
    </div>
  );
}
