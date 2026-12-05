"use client";
import { useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api";
import type { AuthResponse } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import ErrorBox from "@/components/ErrorBox";

// Go back to the page that asked for a login; only same-site paths are allowed.
function nextPath(fallback: string) {
  const n = new URLSearchParams(window.location.search).get("next");
  return n && n.startsWith("/") && !n.startsWith("//") ? n : fallback;
}

// Same rules as RegexValidators.PASSWORD on the server; the server check is the one that counts.
const RULES: [RegExp, string][] = [
  [/^.{8,64}$/, "8 to 64 characters"], [/[a-z]/, "a lowercase letter"], [/[A-Z]/, "an uppercase letter"],
  [/\d/, "a digit"], [/[^A-Za-z0-9\s]/, "a symbol"], [/^\S*$/, "no spaces"],
];

type Field = "name" | "email" | "phone";
const FIELD_HINT: Record<Field, string> = {
  name: "letters, spaces, ' and - only",
  email: "use a standard address ending in .com, .ca, .org or similar",
  phone: "Canadian format, e.g. 519-555-1234",
};

/** Regex validation, live: each field is checked by the server's RegexValidators while the user types. */
function useRegexCheck(type: Field, value: string) {
  const [valid, setValid] = useState<boolean | null>(null);
  useEffect(() => {
    if (!value.trim()) { setValid(null); return; }
    const t = setTimeout(() => {
      api<{ valid: boolean }>("/api/regex/validate", { method: "POST", body: JSON.stringify({ type, value: value.trim() }) })
        .then((r) => setValid(r.valid)).catch(() => setValid(null));
    }, 300);
    return () => clearTimeout(t);
  }, [type, value]);
  return valid;
}

function RegexNote({ type, valid }: { type: Field; valid: boolean | null }) {
  if (valid == null) return null;
  return valid
    ? <p className="tiny ok" style={{ margin: 0 }}>✓ Looks good</p>
    : <p className="tiny" style={{ color: "var(--danger)", margin: 0 }}>✗ Please check this {type === "phone" ? "phone number" : type} ({FIELD_HINT[type]})</p>;
}

export default function RegisterPage() {
  const { login } = useAuth();
  const router = useRouter();
  const [form, setForm] = useState({ name: "", email: "", password: "", confirmPassword: "", phone: "" });
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const missing = useMemo(() => RULES.filter(([r]) => !r.test(form.password)).map(([, m]) => m), [form.password]);

  const nameOk = useRegexCheck("name", form.name);
  const emailOk = useRegexCheck("email", form.email);
  const phoneOk = useRegexCheck("phone", form.phone);
  const mismatch = form.confirmPassword.length > 0 && form.confirmPassword !== form.password;
  const set = (k: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (form.password !== form.confirmPassword) return;
    setBusy(true);
    setError(null);
    try {
      login(await api<AuthResponse>("/api/auth/register", { method: "POST", body: JSON.stringify({ ...form, phone: form.phone || undefined }) }));
      router.push(nextPath("/profile"));
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="card narrow" onSubmit={submit}>
      <h1>Create an account</h1>
      <label>Name<input value={form.name} onChange={set("name")} autoComplete="name" required /></label>
      <RegexNote type="name" valid={nameOk} />
      <label>Email<input type="email" value={form.email} onChange={set("email")} autoComplete="email" required /></label>
      <RegexNote type="email" valid={emailOk} />
      <label>Password<input type="password" value={form.password} onChange={set("password")} autoComplete="new-password" required /></label>
      {form.password && (missing.length > 0
        ? <p className="tiny muted" style={{ margin: 0 }}>Password still needs: {missing.join(", ")}</p>
        : <p className="tiny ok" style={{ margin: 0 }}>✓ Strong password</p>)}
      <label>Confirm password<input type="password" value={form.confirmPassword} onChange={set("confirmPassword")} autoComplete="new-password" required /></label>
      {mismatch && <p className="tiny" style={{ color: "var(--danger)", margin: 0 }}>The two passwords do not match.</p>}
      <label>Phone (optional)<input value={form.phone} onChange={set("phone")} placeholder="519-555-1234" autoComplete="tel" /></label>
      <RegexNote type="phone" valid={phoneOk} />
      <ErrorBox error={error} />
      <button className="btn" disabled={busy || mismatch}>{busy ? "Creating…" : "Sign up"}</button>
      <p className="muted">Have an account? <Link href="/login">Log in</Link></p>
    </form>
  );
}
