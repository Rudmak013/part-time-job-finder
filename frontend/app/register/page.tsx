"use client";
import { useMemo, useState } from "react";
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

export default function RegisterPage() {
  const { login } = useAuth();
  const router = useRouter();
  const [form, setForm] = useState({ name: "", email: "", password: "", confirmPassword: "", phone: "" });
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);
  const missing = useMemo(() => RULES.filter(([r]) => !r.test(form.password)).map(([, m]) => m), [form.password]);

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
      <label>Email<input type="email" value={form.email} onChange={set("email")} autoComplete="email" required /></label>
      <label>Password<input type="password" value={form.password} onChange={set("password")} autoComplete="new-password" required /></label>
      {form.password && missing.length > 0 && <p className="tiny muted">Still needs: {missing.join(", ")}</p>}
      <label>Confirm password<input type="password" value={form.confirmPassword} onChange={set("confirmPassword")} autoComplete="new-password" required /></label>
      {mismatch && <p className="tiny" style={{ color: "var(--danger)", margin: 0 }}>The two passwords do not match.</p>}
      <label>Phone (optional)<input value={form.phone} onChange={set("phone")} placeholder="519-555-1234" autoComplete="tel" /></label>
      <ErrorBox error={error} />
      <button className="btn" disabled={busy || mismatch}>{busy ? "Creating…" : "Sign up"}</button>
      <p className="muted">Have an account? <Link href="/login">Log in</Link></p>
    </form>
  );
}
