"use client";
import { useCallback, useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { CrawlRun, PortalStatus } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import ErrorBox from "@/components/ErrorBox";

interface ImportReport { source: string; rowsRead: number; inserted: number; updated: number; rejected: number; removed: number; problems?: string[] }

export default function AdminPage() {
  const { user, ready } = useAuth();
  const [portals, setPortals] = useState<PortalStatus[]>([]);
  const [runs, setRuns] = useState<CrawlRun[]>([]);
  const [report, setReport] = useState<ImportReport | null>(null);
  const [file, setFile] = useState<File | null>(null);
  const [replace, setReplace] = useState(true);
  const [info, setInfo] = useState("");
  const [error, setError] = useState<unknown>(null);

  const load = useCallback(() => {
    api<PortalStatus[]>("/api/portals").then(setPortals).catch(setError);
    api<CrawlRun[]>("/api/admin/crawls").then(setRuns).catch(setError);
  }, []);

  useEffect(() => { if (user?.role === "ADMIN") load(); }, [user, load]);
  useEffect(() => {
    if (!runs.some((r) => r.status === "RUNNING")) return;
    const t = setInterval(load, 4000);
    return () => clearInterval(t);
  }, [runs, load]);

  if (ready && user?.role !== "ADMIN") return <div className="card narrow">Admins only. Log in with an admin account.</div>;

  const crawl = async (portal: string) => {
    setError(null);
    try { await api(`/api/admin/crawls/${encodeURIComponent(portal)}`, { method: "POST" }); load(); }
    catch (e) { setError(e); }
  };
  const upload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) return;
    const fd = new FormData();
    fd.append("file", file);
    fd.append("replace", String(replace));
    setError(null);
    try { setReport(await api<ImportReport>("/api/admin/import", { method: "POST", body: fd })); load(); }
    catch (err) { setError(err); }
  };
  const reindex = async () => {
    try {
      const r = await api<{ jobs: number; indexedWords: number; buildMillis: number }>("/api/admin/reindex", { method: "POST" });
      setInfo(`Rebuilt: ${r.jobs} jobs, ${r.indexedWords} words in the index, ${r.buildMillis} ms`);
    } catch (e) { setError(e); }
  };

  return (
    <div className="stack">
      <div className="page-head"><div><h1>Overview</h1><p className="muted">Crawlers, data import and search index. Use the tabs above for the feature map, the algorithm tools and hiring status.</p></div></div>
      <ErrorBox error={error} />
      <div className="card">
        <h3>Crawlers</h3>
        <p className="tiny muted">Crawlers drive a real browser (Selenium) and need Chrome or Firefox on the server. Many career sites block cloud servers; a run that is blocked is recorded as BLOCKED, never bypassed.</p>
        <div className="table-wrap"><table>
          <thead><tr><th>Portal</th><th>Author</th><th>Stored</th><th>Status</th><th /></tr></thead>
          <tbody>{portals.map((p) => (
            <tr key={p.portal}><td>{p.portal}</td><td>{p.author}</td><td>{p.jobsStored}</td>
              <td><span className={`status h-${p.hiringStatus}`}>{p.hiringStatus}</span></td>
              <td><button className="btn small" onClick={() => crawl(p.portal)}>Crawl now</button></td></tr>
          ))}</tbody>
        </table></div>
      </div>
      <div className="grid2">
        <form className="card" onSubmit={upload}>
          <h3>Import a crawled CSV</h3>
          <p className="tiny muted">Same columns as the group dataset. Rows already stored are updated, not duplicated.</p>
          <input type="file" accept=".csv" onChange={(e) => setFile(e.target.files?.[0] || null)} />
          <label className="check"><input type="checkbox" checked={replace} onChange={(e) => setReplace(e.target.checked)} />This is a fresh crawl: remove jobs from these sites that are not in the file (closed postings)</label>
          <button className="btn small" disabled={!file}>Import</button>
          {report && <p className="tiny">{report.source}: {report.rowsRead} rows, {report.inserted} new, {report.updated} updated, {report.rejected} rejected, {report.removed} closed jobs removed</p>}
        </form>
        <div className="card">
          <h3>Search structures</h3>
          <p className="tiny muted">Rebuild the inverted index, spell checker and completion tree from the database.</p>
          <button className="btn small" onClick={reindex}>Rebuild now</button>
          {info && <p className="tiny">{info}</p>}
        </div>
      </div>
      <div className="card">
        <h3>Recent crawl runs</h3>
        {runs.length === 0 ? <p className="muted tiny">No crawls run from this server yet.</p> : (
          <div className="table-wrap"><table>
            <thead><tr><th>Started</th><th>Portal</th><th>Status</th><th>Hiring</th><th>Found</th><th>New</th><th>Updated</th><th>Rejected</th><th>Closed removed</th><th>First error</th></tr></thead>
            <tbody>{runs.map((r) => (
              <tr key={r.id}><td>{new Date(r.startedAt).toLocaleString()}</td><td>{r.portal}</td><td>{r.status}</td><td>{r.hiringStatus}</td>
                <td>{r.jobsExtracted}</td><td>{r.jobsSaved}</td><td>{r.jobsUpdated}</td><td>{r.jobsRejected}</td><td>{r.jobsRemoved ?? 0}</td><td className="tiny">{r.errors?.[0]}</td></tr>
            ))}</tbody>
          </table></div>
        )}
      </div>
    </div>
  );
}
