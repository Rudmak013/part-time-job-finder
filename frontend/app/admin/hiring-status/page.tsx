"use client";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { PortalStatus } from "@/lib/types";
import ErrorBox from "@/components/ErrorBox";

const LABEL: Record<string, string> = {
  ACTIVE_LISTINGS: "Hiring", NO_LISTINGS: "Not hiring right now", BLOCKED: "Site blocked the crawler",
  ERROR: "Crawl failed", UNKNOWN: "Not checked live yet",
};

export default function HiringStatusPage() {
  const [rows, setRows] = useState<PortalStatus[] | null>(null);
  const [error, setError] = useState<unknown>(null);
  useEffect(() => { api<PortalStatus[]>("/api/portals").then(setRows).catch(setError); }, []);
  return (
    <div className="stack">
      <div className="page-head"><div><h1>Hiring status by career site</h1>
      <p className="muted">Each site has its own crawler, written by one group member. Status comes from that site&apos;s latest crawl.</p></div></div>
      <ErrorBox error={error} />
      <div className="grid3">
        {rows?.map((r) => (
          <div key={r.portal} className="card">
            <div className="job-head"><b>{r.portal}</b><span className={`status h-${r.hiringStatus}`}>{LABEL[r.hiringStatus] || r.hiringStatus}</span></div>
            <p className="tiny muted">Crawler by {r.author}</p>
            <p>{r.jobsStored} jobs stored</p>
            {r.lastCrawl && <p className="tiny">Last crawl {new Date(r.lastCrawl).toLocaleString()} ({r.lastCrawlStatus}, {r.lastCrawlJobs} found)</p>}
            {r.note && <p className="tiny muted">{r.note}</p>}
            <a className="tiny" href={r.startUrl} target="_blank" rel="noopener noreferrer">Careers site</a>
          </div>
        ))}
      </div>
    </div>
  );
}
