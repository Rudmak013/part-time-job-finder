import { redirect } from "next/navigation";

/** The algorithm tools moved into the admin panel. Old links still work. */
export default function OldToolsPage() {
  redirect("/admin/tools");
}
