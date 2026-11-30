"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import type { JobSummary } from "@/lib/types";
import { displayTitle } from "@/lib/labels";

interface Props {
  job: JobSummary;
  /** The search words, passed to the job page so it can count them on that page (frequency count). */
  query?: string;
  children?: React.ReactNode;
}

const known = (v?: string) => v && v !== "Not specified" ? v : null;

/** One job in a grid. A click anywhere on the card opens the job page. */
export default function JobCard({ job, query, children }: Props) {
  const router = useRouter();
  const href = `/jobs/${job.id}${query ? `?q=${encodeURIComponent(query)}` : ""}`;
  return (
    <article className="card job" onClick={(e) => {
      if ((e.target as HTMLElement).closest("a, button")) return;
      router.push(href);
    }}>
      <Link href={href} className="job-title">{displayTitle(job.title)}</Link>
      <div className="job-company">{job.company}</div>
      <div className="job-location">{job.city ? `${job.city}, ON` : job.location}</div>
      <div className="job-meta">
        {job.hourlyWage != null && <span className="wage">${job.hourlyWage.toFixed(2)} an hour</span>}
        {known(job.jobType) && <span>{job.jobType}</span>}
        {known(job.category) && <span>{job.category}</span>}
      </div>
      {job.snippet && <p className="job-snippet">{job.snippet}</p>}
      {known(job.postedDate) && <div className="job-foot">{job.postedDate}</div>}
      {children}
    </article>
  );
}
