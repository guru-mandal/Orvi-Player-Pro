// Modified for Orvi Player Pro (2026-12-19).
export const siteConfig = {
  name: "Orvi Player Pro",
  version: "v1.3.1",
  description:
    "Advanced mpv-based video player for Android with powerful features, seamless playback, and open-source freedom.",
  url: "https://guru-mandal.github.io/Orvi-Player-Pro",
  ogImage: "https://guru-mandal.github.io/Orvi-Player-Pro/og.jpg",
  icons: {
    icon: "/icon.svg",
    apple: "/apple-icon.png",
  },
  links: {
    github: "https://github.com/guru-mandal/Orvi-Player-Pro",
    releases: "https://github.com/guru-mandal/Orvi-Player-Pro/releases",
    latestRelease: "https://github.com/guru-mandal/Orvi-Player-Pro/releases/latest",
  },
  author: {
    name: "Orvi Player Pro",
    url: "https://github.com/guru-mandal/Orvi-Player-Pro",
  },
} as const;

export type SiteConfig = typeof siteConfig;
