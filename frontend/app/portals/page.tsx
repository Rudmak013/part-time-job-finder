import { redirect } from "next/navigation";

/** Hiring status moved into the admin panel. Old links still work. */
export default function OldPortalsPage() {
  redirect("/admin/hiring-status");
}
