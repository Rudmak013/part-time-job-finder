import type { Metadata } from "next";
import "./globals.css";
import { AuthProvider } from "@/components/AuthProvider";
import NavBar from "@/components/NavBar";
import WakeNotice from "@/components/WakeNotice";

export const metadata: Metadata = {
  title: "Part-Time Job Finder",
  description: "Search part-time jobs crawled from Canadian retail and food-service career sites",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <AuthProvider>
          <NavBar />
          <WakeNotice />
          <main className="container">{children}</main>
        </AuthProvider>
      </body>
    </html>
  );
}
