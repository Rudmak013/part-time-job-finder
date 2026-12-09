"use client";
import { useEffect, useState } from "react";
import { API_URL } from "@/lib/api";

/**
 * Shown while a request is slow, which on the free hosting plan means the server is waking up.
 * Also sends one light request as soon as the site opens, so the server starts waking before the
 * page asks for jobs.
 */
export default function WakeNotice() {
  const [slow, setSlow] = useState(false);
  useEffect(() => {
    const on = (e: Event) => setSlow((e as CustomEvent<boolean>).detail);
    window.addEventListener("ptjf-slow", on);
    fetch(`${API_URL}/api/health`).catch(() => {});
    return () => window.removeEventListener("ptjf-slow", on);
  }, []);
  if (!slow) return null;
  return (
    <div className="wake-notice" role="status">
      <span className="spinner" aria-hidden="true" />
      Starting the job server. After a quiet period this takes up to a minute; it is fast again after that.
    </div>
  );
}
