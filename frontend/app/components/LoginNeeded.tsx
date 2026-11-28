"use client";
import Link from "next/link";
import { usePathname } from "next/navigation";

export default function LoginNeeded({ what }: { what: string }) {
  const next = encodeURIComponent(usePathname() || "/");
  return <div className="card narrow"><p>This page shows your private data, so it needs an account. <Link href={`/login?next=${next}`}>Log in</Link> or <Link href={`/register?next=${next}`}>sign up</Link> to {what}.</p></div>;
}
