"use client";
import { Suspense, useCallback, useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { API_URL, api, qs } from "@/lib/api";
import type { CompletionItem, SearchResponse, TopSearch } from "@/lib/types";
import SearchBox from "@/components/SearchBox";
import JobCard from "@/components/JobCard";
import ErrorBox from "@/components/ErrorBox";
import HowItWorked from "@/components/HowItWorked";
import { useAuth } from "@/components/AuthProvider";

type Facet = "company" | "city" | "category" | "jobType";
interface Filters { companies: Record<string, number>; cities: Record<string, number>; categories: Record<string, number>; jobTypes: Record<string, number>; sorts: string[] }

const SORT_LABELS: Record<string, string> = { relevance: "Relevance", posted: "Date posted", title: "Title A-Z", company: "Company", location: "Location" };
/** Where each kind of non-keyword input belongs. */
const NOT_KEYWORD_HINT: Record<string, string> = {
  "postal code": "Type a city name instead, for example \"cashier in Windsor\".",
  "phone number": "Contact details are not searchable; type a job title instead.",
  "email": "Contact details are not searchable; type a job title instead.",
  "web address": "Search by job title; each job page has an Apply button with the official link.",
  "date": "To see the newest jobs, search a job title and choose Sort by: Date posted.",
  "pay amount": "Pay is shown on each job card; search a job title and look for the hourly wage.",
  "number": "Type a job title instead.",
};
const FILTER_LABELS: Record<Facet, string> = { company: "Company", city: "City", category: "Category", jobType: "Job type" };
const ALL_FACETS: Record<Facet, keyof Filters> = { company: "companies", city: "cities", category: "categories", jobType: "jobTypes" };

function SearchPage() {
  const router = useRouter();
  const { user } = useAuth();
  // Feature numbers (scores, comparisons, index sizes) are for the admin demo only; customers see a plain job board
  const isAdmin = user?.role === "ADMIN";
  const params = useSearchParams();
  const get = (k: string) => params.get(k) || "";
  // One search box: the keywords and the city are shown together, e.g. "cashier in Windsor"
  const joined = (q: string, city: string) => [q, city && (q ? `in ${city}` : city)].filter(Boolean).join(" ");
  const [text, setText] = useState(joined(get("q"), get("city")));
  const [data, setData] = useState<SearchResponse | null>(null);
  const [filters, setFilters] = useState<Filters | null>(null);
  const [top, setTop] = useState<TopSearch[]>([]);
  const [completions, setCompletions] = useState<{ prefix: string; items: CompletionItem[] } | null>(null);
  const [error, setError] = useState<unknown>(null);
  const [loading, setLoading] = useState(false);

  const current = {
    q: get("q"), company: get("company"), city: get("city"), jobType: get("jobType"),
    category: get("category"), sort: get("sort"), page: get("page"),
  };

  const update = useCallback((changes: Record<string, string>) => {
    const next = new URLSearchParams(params.toString());
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    if (!("page" in changes)) next.delete("page");
    router.push(`/search?${next.toString()}`);
  }, [params, router]);

  useEffect(() => {
    api<Filters>("/api/meta/filters").then(setFilters).catch(setError);
  }, []);

  useEffect(() => {
    setText(joined(params.get("q") || "", params.get("city") || ""));
    setLoading(true);
    setError(null);
    api<SearchResponse>(`/api/jobs?${qs({ ...current, size: 24 })}`)
      .then((r) => {
        setData(r);
        // Word completion for the first search word, so the panel can show what the search box offers while typing.
        const first = r.terms[0];
        if (first && first.length >= 2) {
          const prefix = first.slice(0, Math.min(3, first.length));
          api<CompletionItem[]>(`/api/search/suggestions?${qs({ q: prefix, k: 5 })}`)
            .then((items) => setCompletions({ prefix, items }))
            .catch(() => setCompletions(null));
        } else {
          setCompletions(null);
        }
      })
      .catch(setError)
      .finally(() => setLoading(false));
    api<TopSearch[]>("/api/search/top?limit=8").then(setTop).catch(() => {});
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [params.get("q"), params.get("company"), params.get("city"), params.get("jobType"), params.get("category"), params.get("sort"), params.get("page")]);

  const cities = filters ? Object.keys(filters.cities) : [];
  const search = (q: string, w: string) => {
    const city = cities.find((c) => c.toLowerCase() === w.toLowerCase()) || w;
    update({ q, city });
  };

  // Filter counts come from the current search (query + the other filters), so they never promise jobs that are not there.
  const pill = (name: Facet) => {
    const live = data?.facets?.[name];
    const all = filters?.[ALL_FACETS[name]] as Record<string, number> | undefined;
    const values: Record<string, number> = live ? { ...live } : { ...(all || {}) };
    if (current[name] && !(current[name] in values)) values[current[name]] = 0;
    return (
      <span className={`pill${current[name] ? " on" : ""}`} key={name}>
        <select aria-label={FILTER_LABELS[name]} value={current[name]} onChange={(e) => update({ [name]: e.target.value })}>
          <option value="">{FILTER_LABELS[name]}</option>
          {Object.entries(values).sort(([a], [b]) => a.localeCompare(b)).map(([v, n]) => (
            <option key={v} value={v} disabled={n === 0 && v !== current[name]}>{v} ({n})</option>
          ))}
        </select>
      </span>
    );
  };

  const pages = data ? Math.ceil(data.total / data.size) : 0;
  const activeFilters = (Object.keys(FILTER_LABELS) as Facet[]).filter((k) => current[k]).map((k) => `${FILTER_LABELS[k]}: ${current[k]}`);
  const anyFilter = !!(current.company || current.city || current.category || current.jobType);
  const countWords = data?.terms.join(" ") || "";

  return (
    <>
      <div className="search-top">
        <div className="search-top-inner">
          <SearchBox value={text} cities={cities} onChange={setText} onSubmit={search} />
          <div className="pills">
            {pill("company")}
            {pill("jobType")}
            {pill("category")}
            {current.city && pill("city")}
            {anyFilter && (
              <button className="link-btn tiny" onClick={() => update({ company: "", city: "", category: "", jobType: "" })}>Clear filters</button>
            )}
          </div>
        </div>
      </div>

      <div className="results">
        <ErrorBox error={error} />

        {data?.notAKeyword && (
          <div className="notice">
            <b>{data.notAKeyword.value}</b> looks like {/^[aeiou]/.test(data.notAKeyword.type) ? "an" : "a"} {data.notAKeyword.type}, not a job keyword, so no jobs were searched.{" "}
            {NOT_KEYWORD_HINT[data.notAKeyword.type] || "Type a job title instead."}{" "}
            Try for example <button className="link-btn" onClick={() => update({ q: "cashier", city: "" })}>cashier</button>
            {data.notAKeyword.type === "postal code" && <> or <button className="link-btn" onClick={() => update({ q: "", city: "Windsor" })}>jobs in Windsor</button></>}.
          </div>
        )}

        {data?.didYouMean && (
          <div className="notice">
            Did you mean <button className="link-btn" onClick={() => update({ q: data.didYouMean! })}>{data.didYouMean}</button>
            {data.didYouMeanResults != null && <span className="muted"> ({data.didYouMeanResults} jobs)</span>}?
          </div>
        )}

        {isAdmin && data && data.query && !data.notAKeyword && <HowItWorked data={data} completions={completions} />}

        {data && !data.notAKeyword && (
          <div className="result-bar">
            <span className="muted">
              {data.query ? <><b style={{ color: "var(--text-strong)" }}>{data.phrase ? `"${data.terms.join(" ")}"` : data.query}</b> jobs</> : "Jobs"}
              {current.city && <> in <b style={{ color: "var(--text-strong)" }}>{current.city}</b></>}
              {" · "}{data.total} result{data.total === 1 ? "" : "s"}
            </span>
            <span className="row">
              <label className="row" style={{ flexDirection: "row", fontWeight: 400, fontSize: ".85rem", color: "var(--muted)" }}>
                Sort by
                <select aria-label="Sort" value={current.sort || "relevance"} onChange={(e) => update({ sort: e.target.value === "relevance" ? "" : e.target.value })}>
                  {(filters?.sorts || Object.keys(SORT_LABELS)).map((s) => <option key={s} value={s}>{SORT_LABELS[s] || s}</option>)}
                </select>
              </label>
              <a className="btn ghost small" href={`${API_URL}/api/jobs/export?${qs(current)}`}>Export CSV</a>
            </span>
          </div>
        )}

        {loading && !data && <p className="muted">Loading…</p>}
        {data && data.results.length === 0 && !data.didYouMean && !data.notAKeyword && (
          <div className="empty">
            <p style={{ margin: "0 0 .6rem" }}><b>No jobs matched{data.query ? <> &quot;{data.query}&quot;</> : null}.</b></p>
            {activeFilters.length > 0 ? (
              <>
                <p style={{ margin: "0 0 .8rem" }}>Active filters: {activeFilters.join(", ")}</p>
                {data.relaxations?.length > 0 && (
                  <div className="chips relax">
                    {data.relaxations.map((r) => (
                      <button key={r.filter} className="btn ghost small" onClick={() => update({ [r.filter]: "" })}>
                        Remove {FILTER_LABELS[r.filter]}: {r.value} ({r.total} job{r.total === 1 ? "" : "s"})
                      </button>
                    ))}
                  </div>
                )}
                <button className="btn small" onClick={() => update({ company: "", city: "", category: "", jobType: "" })}>Clear filters</button>
              </>
            ) : <p style={{ margin: 0 }}>Check the spelling or try a broader word, for example &quot;cashier&quot;.</p>}
          </div>
        )}

        <div className="job-grid">
          {data?.results.map((h, i) => (
            <JobCard key={h.job.id} job={h.job} query={countWords}>
              {isAdmin && data.terms.length > 0 && (
                <div className="score">
                  <span className="rank">#{data.page * data.size + i + 1}</span>
                  Score {h.score} · {Object.entries(h.occurrences).map(([w, n]) => `"${w}" ×${n}`).join(", ")}
                </div>
              )}
            </JobCard>
          ))}
        </div>

        {pages > 1 && data && (
          <div className="pager">
            <button className="btn ghost small" disabled={data.page === 0} onClick={() => update({ page: String(data.page - 1) })}>Previous</button>
            <span>Page {data.page + 1} of {pages}</span>
            <button className="btn ghost small" disabled={data.page + 1 >= pages} onClick={() => update({ page: String(data.page + 1) })}>Next</button>
          </div>
        )}

        {top.length > 0 && (
          <div className="most-searched">
            <h3 className="section-title">Popular searches</h3>
            <div className="chips">
              {top.map((t) => <button key={t.query} className="chip" onClick={() => update({ q: t.query })}>{t.query} <span className="muted">· {t.count}</span></button>)}
            </div>
          </div>
        )}
      </div>
    </>
  );
}

export default function Search() {
  return (
    <Suspense fallback={<p className="muted">Loading…</p>}>
      <SearchPage />
    </Suspense>
  );
}
