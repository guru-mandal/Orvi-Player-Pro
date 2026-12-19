// Modified for Orvi Player (2026-12-13).
/**
 * @file page.tsx
 * @description Home page component acting as the main landing page.
 * Composes various sections like Hero, Features, Downloads, etc.
 * @module app/page
 */

import { DownloadsSection } from "@/components/sections/downloads";
import { FeaturesSection } from "@/components/sections/features";
import { Footer } from "@/components/sections/footer";
import { Header } from "@/components/sections/header";
import { HeroSection } from "@/components/sections/hero";
import { ScreenshotsSection } from "@/components/sections/screenshots";
import {
  getLatestRelease,
  getRepositoryStats,
} from "@/lib/github";
import { siteConfig } from "@/lib/site";

export default async function Home() {
  const latestRelease = await getLatestRelease();
  const repoStats = await getRepositoryStats();
  const version = latestRelease?.tag_name || siteConfig.version;

  return (
    <main className="bg-background text-foreground">
      <Header downloadUrl={latestRelease?.html_url} />
      <HeroSection
        version={version}
        downloadUrl={latestRelease?.html_url}
        stars={repoStats?.stars}
      />
      <FeaturesSection />
      <DownloadsSection downloadUrl={latestRelease?.html_url} />
      <ScreenshotsSection />
      <Footer />
    </main>
  );
}
