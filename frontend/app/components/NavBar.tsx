"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useAuth } from "./AuthProvider";

export default function NavBar() {
  const { user, logout } = useAuth();
  const path = usePathname();
  const router = useRouter();
  const link = (href: string, label: string) => (
    <Link href={href} className={path === href ? "active" : ""}>{label}</Link>
  );
  return (
    <header className="nav">
      <div className="nav-inner">
        <Link href="/" className="brand"><span className="brand-mark">PT</span>Part-Time Job Finder</Link>
        <nav>
          {link("/", "Home")}
          {link("/search", "Find jobs")}
          {link("/portals", "Hiring status")}
          {link("/tools", "Tools")}
          {user && link("/saved", "Saved")}
          {user && link("/applications", "Applications")}
          {user && link("/profile", "For you")}
          {user?.role === "ADMIN" && link("/admin", "Admin")}
        </nav>
        <div className="nav-user">
          {user ? (
            <>
              <span className="avatar" title={user.email}>{user.name.split(" ").map((w) => w[0]).join("").slice(0, 2).toUpperCase()}</span>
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
