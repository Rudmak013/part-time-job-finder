"use client";
import { useState } from "react";
import Link from "next/link";
import { api } from "@/lib/api";
import type { ApplyInfo } from "@/lib/types";
import { useAuth } from "./AuthProvider";
import ErrorBox from "./ErrorBox";

const LABELS: Record<string, string> = { APPLIED: "Yes, I applied", NOT_YET: "Not yet", UNABLE_TO_APPLY: "I couldn't apply" };

/** Step 1: confirm leaving for the official site. Step 2: ask how it went and record feedback. */
export default function ApplyDialog({ info, onClose, onRecorded }: { info: ApplyInfo; onClose: () => void; onRecorded: () => void }) {
  const { user } = useAuth();
  const [step, setStep] = useState<"confirm" | "feedback" | "done">("confirm");
  const [notes, setNotes] = useState("");
  const [error, setError] = useState<unknown>(null);

  const open = () => {
    window.open(info.applyUrl, "_blank", "noopener,noreferrer");
    setStep(user ? "feedback" : "done");
  };

  const send = async (response: string) => {
    setError(null);
    try {
      await api("/api/feedback", { method: "POST", body: JSON.stringify({ jobId: info.jobId, response, notes: notes || undefined }) });
      setStep("done");
      onRecorded();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-labelledby="apply-title">
      <div className="dialog">
        <h3 id="apply-title">Apply: {info.title}</h3>
        <p className="muted">{info.company} · {info.location}</p>
        {step === "confirm" && (
          <>
            <p>{info.notice}</p>
            <div className="row">
              <button className="btn" onClick={open}>Open the official posting</button>
              <button className="btn ghost" onClick={onClose}>Cancel</button>
            </div>
          </>
        )}
        {step === "feedback" && (
          <>
            <p>When you are done on the company site, tell us how it went. &quot;Yes&quot; adds it to your application tracker as Applied.</p>
            <textarea placeholder="Notes (optional)" maxLength={2000} value={notes} onChange={(e) => setNotes(e.target.value)} />
            <div className="row">
              {info.feedbackOptions.map((o) => (
                <button key={o} className={o === "APPLIED" ? "btn" : "btn ghost"} onClick={() => send(o)}>{LABELS[o] || o}</button>
              ))}
            </div>
            <ErrorBox error={error} />
          </>
        )}
        {step === "done" && (
          <>
            <p>{user ? "Thanks, your answer is saved." : <>The posting opened in a new tab. <Link href="/login">Log in</Link> to track applications.</>}</p>
            <button className="btn" onClick={onClose}>Close</button>
          </>
        )}
      </div>
    </div>
  );
}
