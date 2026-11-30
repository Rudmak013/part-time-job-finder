"use client";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { SavedJobView } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import JobCard from "@/components/JobCard";
import ErrorBox from "@/components/ErrorBox";
import LoginNeeded from "@/components/LoginNeeded";

export default function SavedPage() {
  const { user, ready } = useAuth();
  const [items, setItems] = useState<SavedJobView[] | null>(null);
  const [error, setError] = useState<unknown>(null);

  useEffect(() => {
    if (user) api<SavedJobView[]>("/api/saved-jobs").then(setItems).catch(setError);
  }, [user]);

  if (ready && !user) return <LoginNeeded what="see your saved jobs" />;

  const remove = async (jobId: string) => {
    try {
      await api(`/api/saved-jobs/${jobId}`, { method: "DELETE" });
      setItems((list) => list?.filter((s) => s.jobId !== jobId) ?? null);
    } catch (e) { setError(e); }
  };

  return (
    <div className="stack">
      <div className="page-head"><div><h1>Saved jobs</h1><p className="muted">Jobs you bookmarked to come back to.</p></div></div>
      <ErrorBox error={error} />
      {items?.length === 0 && <div className="empty">Nothing saved yet. Open a job and press the heart button.</div>}
      <div className="job-grid">
      {items?.map((s) => s.job ? (
        <JobCard key={s.jobId} job={s.job}>
          <div className="row tiny"><span className="muted">Saved {new Date(s.savedAt).toLocaleDateString()}</span>
            <button className="link-btn" onClick={() => remove(s.jobId)}>Remove</button></div>
        </JobCard>
      ) : (
        <div key={s.jobId} className="card muted">This job is no longer listed. <button className="link-btn" onClick={() => remove(s.jobId)}>Remove</button></div>
      ))}
      </div>
    </div>
  );
}
