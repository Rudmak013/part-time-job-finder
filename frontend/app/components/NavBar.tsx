"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "./AuthProvider";

/** Pages of the admin panel (only admins see these links). */
export const ADMIN_LINKS: [string, string][] = [
  ["/admin", "Overview"],
  ["/admin/features", "Features & code"],
  ["/admin/tools", "Algorithm tools"],
  ["/admin/hiring-status", "Hiring status"],
];

/**
 * Two headers: the customer site (a normal job board) and, under /admin, the admin panel.
 * Customers never see links to the algorithm tools or the crawler status.
 */
export default function NavBar() {
  const { user, logout } = useAuth();
  const path = usePathname();
  const router = useRouter();
  const isAdmin = user?.role === "ADMIN";
  const inAdmin = path === "/admin" || path.startsWith("/admin/");
  const link = (href: string, label: string) => (
    <Link href={href} className={path === href ? "active" : ""}>{label}</Link>
  );
  const initials = user ? user.name.split(" ").map((w) => w[0]).join("").slice(0, 2).toUpperCase() : "";

  if (inAdmin) {
    return (
      <header className="nav nav-admin">
        <div className="nav-inner">
          <Link href="/admin" className="brand"><span className="brand-mark">PT</span>Admin panel</Link>
          <nav>{isAdmin && ADMIN_LINKS.map(([href, label]) => (
            <Link key={href} href={href} className={path === href ? "active" : ""}>{label}</Link>
          ))}</nav>
          <div className="nav-user">
            <Link href="/" className="btn ghost small">Customer site</Link>
            {user && <button className="btn ghost small" onClick={() => { logout(); router.push("/"); }}>Log out</button>}
          </div>
        </div>
      </header>
    );
  }

  return (
    <header className="nav">
      <div className="nav-inner">
        <Link href="/search" className="brand"><span className="brand-mark">PT</span>Part-Time Job Finder</Link>
        <nav>
          {link("/search", "Find jobs")}
          {user && link("/saved", "Saved")}
          {user && link("/applications", "Applications")}
          {user && link("/profile", "For you")}
        </nav>
        <div className="nav-user">
          {isAdmin && <Link href="/admin" className="btn ghost small">Admin panel</Link>}
          {user ? (
            <>
              <Link href="/account" className={`avatar${path === "/account" ? " on" : ""}`} title={`Profile: ${user.email}`} aria-label="Your profile">{initials}</Link>
              <button className="btn ghost small" onClick={() => { logout(); router.push("/"); }}>Log out</button>
            </>
          ) : (
            <>
              {link("/login", "Log in")}
              <Link href="/register" className="btn small">Sign up</Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
