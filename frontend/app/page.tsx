"use client";
import { useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import type { RecentFeed, TopSearch } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import SearchBox from "@/components/SearchBox";
import JobCard from "@/components/JobCard";
import ErrorBox from "@/components/ErrorBox";

/** Home: the What / Where search, popular searches, then jobs added or updated since the user's last application. */
export default function Home() {
  const router = useRouter();
  const { user, ready } = useAuth();
  const [what, setWhat] = useState("");
  const [where, setWhere] = useState("");
  const [feed, setFeed] = useState<RecentFeed | null>(null);
  const [cities, setCities] = useState<Record<string, number>>({});
  const [stats, setStats] = useState<{ jobs: number; sites: number } | null>(null);
  const [top, setTop] = useState<TopSearch[]>([]);
  const [error, setError] = useState<unknown>(null);

  useEffect(() => {
    if (!ready) return;
    setError(null);
    api<RecentFeed>("/api/jobs/recent?limit=12").then(setFeed).catch(setError);
  }, [ready, user]);

  useEffect(() => {
    api<{ companies: Record<string, number>; cities: Record<string, number> }>("/api/meta/filters")
      .then((f) => {
        setCities(f.cities);
        setStats({ jobs: Object.values(f.companies).reduce((a, b) => a + b, 0), sites: Object.keys(f.companies).length });
      })
      .catch(() => {});
    api<TopSearch[]>("/api/search/top?limit=6").then(setTop).catch(() => {});
  }, []);

  const go = (q: string, w: string) => {
    const city = Object.keys(cities).find((c) => c.toLowerCase() === w.toLowerCase()) || w;
    const p = new URLSearchParams();
    if (q) p.set("q", q);
    if (city) p.set("city", city);
    router.push(`/search?${p.toString()}`);
  };

  const sinceText = feed?.since ? new Date(feed.since).toLocaleString() : "";
  const newOnes = feed?.basis === "since-last-application" && feed.newCount > 0;

  return (
    <>
      <section className="home-hero">
        <h1>Find part-time work in Ontario</h1>
        <p className="lead">Openings from Walmart, Tim Hortons, McDonald&apos;s, Starbucks and Canadian Tire, in one search.</p>
        <SearchBox what={what} where={where} cities={Object.keys(cities)} onWhat={setWhat} onWhere={setWhere} onSubmit={go} />
        {top.length > 0 && (
          <div className="chips">
            <span className="muted tiny" style={{ alignSelf: "center" }}>Popular:</span>
            {top.map((t) => <button key={t.query} className="chip" onClick={() => go(t.query, "")}>{t.query}</button>)}
          </div>
        )}
        {stats && (
          <div className="hero-stats">
            <span><b>{stats.jobs}</b>open jobs</span>
            <span><b>{stats.sites}</b>employers</span>
            <span><b>{Object.keys(cities).length}</b>cities</span>
          </div>
        )}
      </section>

      <section className="feed">
        <div className="feed-tabs"><span>{newOnes ? "New since your last application" : "Latest jobs"}</span></div>
        <div className="page-head" style={{ marginBottom: ".8rem" }}>
          <p className="muted" style={{ margin: 0 }}>
            {feed?.basis === "since-last-application"
              ? feed.newCount > 0
                ? `${feed.newCount} job${feed.newCount === 1 ? "" : "s"} added or updated after ${sinceText}.`
                : `Nothing new since your last application (${sinceText}). These are the latest jobs.`
              : user
                ? "Track an application and this list will show what is new since then."
                : <><Link href="/login">Sign in</Link> to see what is new since your last application.</>}
          </p>
          <Link href="/search" className="btn ghost small">See all jobs</Link>
        </div>

        <ErrorBox error={error} />
        {!feed && !error && <p className="muted">Loading…</p>}
        {feed && feed.jobs.length === 0 && (
          <div className="empty"><p style={{ margin: 0 }}>No jobs in the app yet. <Link href="/search">Go to search</Link>.</p></div>
        )}
        <div className="job-grid">
        {feed?.jobs.map((r) => (
          <JobCard key={r.job.id} job={r.job}>
            {r.changedAt && (
              <div className="job-foot">
                {r.newSinceLastApplication && <span className="badge-new">New</span>}
                Added or updated {new Date(r.changedAt).toLocaleDateString()}
              </div>
            )}
          </JobCard>
        ))}
        </div>
      </section>
    </>
  );
}
