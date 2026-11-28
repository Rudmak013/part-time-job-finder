"use client";
import { useEffect, useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api";
import type { ApplicationStatus, JobApplication } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import ErrorBox from "@/components/ErrorBox";
import LoginNeeded from "@/components/LoginNeeded";

const ORDER: ApplicationStatus[] = ["INTERESTED", "APPLIED", "INTERVIEW", "OFFER", "ACCEPTED", "DECLINED", "REJECTED", "WITHDRAWN"];
const nice = (s: string) => s.charAt(0) + s.slice(1).toLowerCase();

export default function ApplicationsPage() {
  const { user, ready } = useAuth();
  const [apps, setApps] = useState<JobApplication[] | null>(null);
  const [moves, setMoves] = useState<Record<string, ApplicationStatus[]>>({});
  const [error, setError] = useState<unknown>(null);

  useEffect(() => {
    if (!user) return;
    api<JobApplication[]>("/api/applications").then(setApps).catch(setError);
    api<Record<string, ApplicationStatus[]>>("/api/applications/transitions").then(setMoves).catch(setError);
  }, [user]);

  if (ready && !user) return <LoginNeeded what="track your applications" />;

  const replace = (a: JobApplication) => setApps((list) => list?.map((x) => (x.id === a.id ? a : x)) ?? null);

  const move = async (a: JobApplication, status: ApplicationStatus) => {
    setError(null);
    try { replace(await api<JobApplication>(`/api/applications/${a.id}`, { method: "PATCH", body: JSON.stringify({ status }) })); }
    catch (e) { setError(e); }
  };
  const saveNotes = async (a: JobApplication, notes: string) => {
    if (notes === (a.notes || "")) return;
    try { replace(await api<JobApplication>(`/api/applications/${a.id}`, { method: "PATCH", body: JSON.stringify({ notes }) })); }
    catch (e) { setError(e); }
  };
  const remove = async (a: JobApplication) => {
    try {
      await api(`/api/applications/${a.id}`, { method: "DELETE" });
      setApps((list) => list?.filter((x) => x.id !== a.id) ?? null);
    } catch (e) { setError(e); }
  };

  const counts = ORDER.map((s) => [s, apps?.filter((a) => a.status === s).length || 0] as const).filter(([, n]) => n > 0);

  return (
    <div className="stack">
      <div className="page-head"><div><h1>Applications</h1><p className="muted">Track each job from interest to offer.</p></div></div>
      {counts.length > 0 && <div className="stat-row">{counts.map(([s, n]) => <div key={s} className="stat"><b>{n}</b><span>{nice(s)}</span></div>)}</div>}
      <ErrorBox error={error} />
      {apps?.length === 0 && <div className="empty">No applications yet. Open a job and choose Apply or Track application.</div>}
      {apps?.map((a) => (
        <div key={a.id} className="card">
          <div className="job-head">
            <Link href={`/jobs/${a.jobId}`} className="job-title">{a.jobTitle}</Link>
            <span className={`status s-${a.status}`}>{nice(a.status)}</span>
          </div>
          <div className="muted tiny">{a.company} · updated {new Date(a.updatedAt).toLocaleString()}{a.appliedAt && <> · applied {new Date(a.appliedAt).toLocaleDateString()}</>}</div>
          <div className="row">
            {(moves[a.status] || []).map((s) => <button key={s} className="btn ghost small" onClick={() => move(a, s)}>Mark {nice(s)}</button>)}
            {(moves[a.status] || []).length === 0 && <span className="tiny muted">Final status</span>}
            <button className="link-btn tiny" onClick={() => remove(a)}>Delete</button>
          </div>
          <textarea defaultValue={a.notes || ""} placeholder="Notes" maxLength={2000} onBlur={(e) => saveNotes(a, e.target.value)} />
          {a.history && a.history.length > 0 && (
            <details><summary className="tiny">History</summary>
              <ul className="plain tiny">{a.history.map((h, i) => <li key={i}>{new Date(h.at).toLocaleString()}: {h.from ? `${nice(h.from)} → ` : ""}{nice(h.to)}</li>)}</ul>
            </details>
          )}
        </div>
      ))}
    </div>
  );
}
