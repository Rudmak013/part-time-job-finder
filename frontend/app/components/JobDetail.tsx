"use client";
import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { ApiError, api } from "@/lib/api";
import type { ApplyInfo, JobPosting } from "@/lib/types";
import { displayTitle } from "@/lib/labels";
import { useAuth } from "./AuthProvider";
import ApplyDialog from "./ApplyDialog";
import ErrorBox from "./ErrorBox";
import { BriefcaseIcon, ClockIcon, ExternalIcon, HeartIcon, MoneyIcon, PinIcon, TagIcon } from "./Icons";

const known = (v?: string) => (v && v !== "Not specified" ? v : null);

/** One job: header with Apply / Save / Track, the job facts and the full description. Used by the side pane and the job page. */
export default function JobDetail({ id, variant }: { id: string; variant: "pane" | "page" }) {
  const { user } = useAuth();
  const [job, setJob] = useState<JobPosting | null>(null);
  const [saved, setSaved] = useState(false);
  const [apply, setApply] = useState<ApplyInfo | null>(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState<unknown>(null);

  const load = useCallback(() => {
    setJob(null);
    setError(null);
    setMessage("");
    api<{ job: JobPosting; saved: boolean }>(`/api/jobs/${id}`)
      .then((r) => { setJob(r.job); setSaved(r.saved); })
      .catch(setError);
  }, [id]);

  useEffect(load, [load, user]);

  const toggleSave = async () => {
    setError(null);
    try {
      await api(`/api/saved-jobs/${id}`, { method: saved ? "DELETE" : "POST" });
      setSaved(!saved);
    } catch (e) { setError(e); }
  };

  const track = async () => {
    setError(null);
    try {
      await api("/api/applications", { method: "POST", body: JSON.stringify({ jobId: id }) });
      setMessage("Added to your applications as Interested.");
    } catch (e) { setError(e); }
  };

  if (!job) {
    if (error instanceof ApiError && error.status === 404) {
      return (
        <div className="empty">
          <p style={{ margin: "0 0 .6rem" }}><b>This job is no longer listed.</b></p>
          <p style={{ margin: 0 }}>It was removed after a newer crawl found it closed on the employer&apos;s site, or the link is wrong.</p>
        </div>
      );
    }
    return <div style={{ padding: "1.5rem" }}><ErrorBox error={error} />{!error && <p className="muted">Loading…</p>}</div>;
  }

  const Title = variant === "page" ? "h1" : "h2";
  return (
    <>
      <div className="jd-head">
        <Title>
          {variant === "pane"
            ? <Link href={`/jobs/${id}`} style={{ color: "inherit" }}>{displayTitle(job.title)}</Link>
            : displayTitle(job.title)}
        </Title>
        <div className="jd-company">{job.company}</div>
        <div className="jd-location">{job.location}</div>
        {job.hourlyWage != null && <div><b>${job.hourlyWage.toFixed(2)} an hour</b>{known(job.jobType) && <> · {job.jobType}</>}</div>}
        <div className="jd-actions">
          <button className="btn big" onClick={() => api<ApplyInfo>(`/api/jobs/${id}/apply`).then(setApply).catch(setError)}>
            Apply on company site <ExternalIcon />
          </button>
          {user ? (
            <>
              <button className="btn secondary icon-btn" onClick={toggleSave} aria-label={saved ? "Unsave job" : "Save job"}
                      title={saved ? "Saved" : "Save job"} style={saved ? { color: "var(--accent)" } : undefined}>
                <HeartIcon filled={saved} />
              </button>
              <button className="btn secondary" onClick={track}>Track application</button>
            </>
          ) : <span className="muted tiny"><Link href={`/login?next=/jobs/${id}`}>Sign in</Link> to save or track this job.</span>}
        </div>
        {message && <p className="ok" style={{ margin: ".4rem 0 0" }}>{message}</p>}
        <ErrorBox error={error} />
      </div>

      <div className="jd-body">
        <section className="jd-section">
          <h3>Job details</h3>
          <div className="jd-facts">
            <div className="jd-fact"><MoneyIcon /><div><b>Pay</b><span className={job.hourlyWage == null ? "muted" : ""}>{job.hourlyWage != null ? `$${job.hourlyWage.toFixed(2)} an hour` : "Not provided by employer"}</span></div></div>
            <div className="jd-fact"><BriefcaseIcon /><div><b>Job type</b><span className={known(job.jobType) ? "" : "muted"}>{known(job.jobType) || "Not provided by employer"}</span></div></div>
            <div className="jd-fact"><TagIcon /><div><b>Category</b><span>{job.category || "Other"}</span></div></div>
            <div className="jd-fact"><ClockIcon /><div><b>Posted</b><span className={known(job.postedDate) ? "" : "muted"}>{known(job.postedDate) || "Not provided"}</span></div></div>
            <div className="jd-fact"><PinIcon /><div><b>Location</b><span>{job.city ? `${job.city}, ON` : job.location}</span></div></div>
          </div>
        </section>

        <section className="jd-section">
          <h3>Full job description</h3>
          <div className="jd-desc">
            {job.description && job.description !== "Not specified"
              ? job.description
              : <span className="muted">The career site did not publish a description for this posting. Open it on the company site for the details.</span>}
          </div>
        </section>

        <div className="source-box tiny">
          <div><b>Source:</b> <a href={job.sourceUrl} target="_blank" rel="noopener noreferrer">{job.sourceUrl}</a></div>
          {job.lastSeenAt && (
            <div><b>{job.origin === "crawl" ? "Last crawled" : "Last updated in this app"}:</b> {new Date(job.lastSeenAt).toLocaleString()}</div>
          )}
          <div className="muted">The employer&apos;s site is the authority: the job may have closed since it was collected.</div>
        </div>
      </div>

      {apply && <ApplyDialog info={apply} onClose={() => setApply(null)} onRecorded={() => setMessage("Feedback saved.")} />}
    </>
  );
}
