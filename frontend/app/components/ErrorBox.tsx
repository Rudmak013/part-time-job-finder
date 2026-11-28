import { ApiError } from "@/lib/api";

export default function ErrorBox({ error }: { error: unknown }) {
  if (!error) return null;
  const e = error instanceof ApiError ? error : null;
  const msg = e ? e.message : error instanceof Error ? error.message : String(error);
  return (
    <div className="error" role="alert">
      {msg}
      {e && Object.keys(e.fieldErrors).length > 0 && (
        <ul>{Object.entries(e.fieldErrors).map(([f, m]) => <li key={f}><b>{f}</b>: {m}</li>)}</ul>
      )}
      {e?.correlationId && <div className="tiny">Reference: {e.correlationId}</div>}
    </div>
  );
}
