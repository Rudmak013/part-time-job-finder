import { redirect } from "next/navigation";

/** The site has one job page: Find jobs. The address "/" opens it. */
export default function Home() {
  redirect("/search");
}
