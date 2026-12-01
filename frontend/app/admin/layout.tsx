"use client";
import Link from "next/link";
import { useAuth } from "@/components/AuthProvider";

/**
 * Gate for every page under /admin. The real protection is on the server: every /api/admin,
 * /api/portals and /api/stats call needs a token with the ADMIN role (SecurityConfig).
 * This check only decides what the browser shows.
 */
export default function AdminLayout({ children }: { children: React.ReactNode }) {
  const { user, ready } = useAuth();
  if (!ready) return <p className="muted">Loading…</p>;
  if (!user) {
    return (
      <div className="card narrow">
        <h1>Admin panel</h1>
        <p>Log in with an admin account to continue.</p>
        <Link href="/login?next=/admin" className="btn">Log in</Link>
      </div>
    );
  }
  if (user.role !== "ADMIN") {
    return (
      <div className="card narrow">
        <h1>Admins only</h1>
        <p className="muted">This account ({user.email}) is a customer account. <Link href="/">Back to job search</Link></p>
      </div>
    );
  }
  return <div className="admin-area">{children}</div>;
}
