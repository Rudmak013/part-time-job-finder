import Link from "next/link";
import type { JobSummary } from "@/lib/types";
import { displayTitle } from "@/lib/labels";

interface Props {
  job: JobSummary;
  selected?: boolean;
  /** When given, a click on the card selects it (side pane) instead of opening the job page. */
  onSelect?: (id: string) => void;
  children?: React.ReactNode;
}

const known = (v?: string) => v && v !== "Not specified" ? v : null;

export default function JobCard({ job, selected, onSelect, children }: Props) {
  const select = (e: React.MouseEvent) => {
    if (!onSelect || window.matchMedia("(max-width: 900px)").matches) return;   // phones open the job page
    e.preventDefault();
    onSelect(job.id);
  };
  return (
    <article className={`card job${selected ? " selected" : ""}`} onClick={select}>
      <div className="job-head">
        <Link href={`/jobs/${job.id}`} className="job-title" onClick={select}>{displayTitle(job.title)}</Link>
      </div>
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
