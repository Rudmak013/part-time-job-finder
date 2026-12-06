"use client";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { AuthResponse } from "@/lib/types";
import { useAuth } from "@/components/AuthProvider";
import ErrorBox from "@/components/ErrorBox";
import LoginNeeded from "@/components/LoginNeeded";

/** Profile: the logged-in user's name, email, phone and password. Opened from the initials icon in the header. */
export default function AccountPage() {
  const { user, ready, login } = useAuth();
  const [form, setForm] = useState({ name: "", email: "", phone: "", currentPassword: "" });
  const [pw, setPw] = useState({ currentPassword: "", newPassword: "", confirmPassword: "" });
  const [profileMsg, setProfileMsg] = useState("");
  const [pwMsg, setPwMsg] = useState("");
  const [profileError, setProfileError] = useState<unknown>(null);
  const [pwError, setPwError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (user) setForm({ name: user.name, email: user.email, phone: user.phone || "", currentPassword: "" });
  }, [user]);

  if (!ready) return <p className="muted">Loading…</p>;
  if (!user) return <LoginNeeded what="see your profile" />;

  const emailChanged = form.email.trim().toLowerCase() !== user.email;
  const initials = user.name.split(" ").map((w) => w[0]).join("").slice(0, 2).toUpperCase();

  const saveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true); setProfileError(null); setProfileMsg("");
    try {
      const r = await api<AuthResponse>("/api/users/me", {
        method: "PUT",
        body: JSON.stringify({ name: form.name, email: form.email, phone: form.phone || undefined,
          currentPassword: emailChanged ? form.currentPassword : undefined }),
      });
      login(r);
      setProfileMsg("Profile saved.");
    } catch (err) { setProfileError(err); } finally { setBusy(false); }
  };

  const savePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true); setPwError(null); setPwMsg("");
    try {
      login(await api<AuthResponse>("/api/users/me/password", { method: "PUT", body: JSON.stringify(pw) }));
      setPw({ currentPassword: "", newPassword: "", confirmPassword: "" });
      setPwMsg("Password changed.");
    } catch (err) { setPwError(err); } finally { setBusy(false); }
  };

  return (
    <div className="stack account">
      <div className="account-head">
        <span className="avatar big">{initials}</span>
        <div>
          <h1 style={{ margin: 0 }}>{user.name}</h1>
          <p className="muted" style={{ margin: 0 }}>{user.email}{user.role === "ADMIN" && " · Admin"}</p>
        </div>
      </div>

      <div className="grid2">
        <form className="card" onSubmit={saveProfile}>
          <h3>Profile</h3>
          <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} autoComplete="name" required /></label>
          <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} autoComplete="email" required /></label>
          <p className="tiny muted" style={{ margin: 0 }}>Use a standard address ending in .com, .ca, .org or similar.</p>
          {emailChanged && (
            <label>Current password (needed to change your email)
              <input type="password" value={form.currentPassword} onChange={(e) => setForm({ ...form, currentPassword: e.target.value })} autoComplete="current-password" required />
            </label>
          )}
          <label>Phone (optional)<input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="519-555-1234" autoComplete="tel" /></label>
          <ErrorBox error={profileError} />
          {profileMsg && <p className="ok" style={{ margin: 0 }}>✓ {profileMsg}</p>}
          <button className="btn" disabled={busy}>Save profile</button>
        </form>

        <form className="card" onSubmit={savePassword}>
          <h3>Change password</h3>
          <label>Current password<input type="password" value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} autoComplete="current-password" required /></label>
          <label>New password<input type="password" value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} autoComplete="new-password" required /></label>
          <p className="tiny muted" style={{ margin: 0 }}>8 to 64 characters with a lowercase letter, an uppercase letter, a digit and a symbol, no spaces.</p>
          <label>Confirm new password<input type="password" value={pw.confirmPassword} onChange={(e) => setPw({ ...pw, confirmPassword: e.target.value })} autoComplete="new-password" required /></label>
          {pw.confirmPassword && pw.confirmPassword !== pw.newPassword && <p className="tiny" style={{ color: "var(--danger)", margin: 0 }}>The two passwords do not match.</p>}
          <ErrorBox error={pwError} />
          {pwMsg && <p className="ok" style={{ margin: 0 }}>✓ {pwMsg}</p>}
          <button className="btn" disabled={busy || (pw.confirmPassword !== "" && pw.confirmPassword !== pw.newPassword)}>Change password</button>
        </form>
      </div>
    </div>
  );
}
