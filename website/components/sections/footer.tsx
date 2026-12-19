"use client";

import { Github } from "lucide-react";

export function Footer() {
  return (
    <footer className="bg-background border-t border-foreground/5 py-12 px-4 sm:px-6 lg:px-8 relative overflow-hidden">
      <div className="max-w-7xl mx-auto relative z-10">
        <div className="flex flex-col sm:flex-row items-center justify-center gap-6 text-center sm:text-left">
          <a
            href="https://github.com/guru-mandal/Orvi-Player-Pro"
            target="_blank"
            rel="noopener noreferrer"
            className="text-sm text-muted-foreground hover:text-primary transition-colors flex items-center gap-2 justify-center"
          >
            <Github className="w-4 h-4" />
            GitHub
          </a>
          <span className="hidden sm:inline text-muted-foreground/30">•</span>
          <a
            href="https://guru-mandal.github.io/Orvi-Player-Pro/privacy-policy.html"
            target="_blank"
            rel="noopener noreferrer"
            className="text-sm text-muted-foreground hover:text-primary transition-colors"
          >
            Privacy Policy
          </a>
          <span className="hidden sm:inline text-muted-foreground/30">•</span>
          <a
            href="https://github.com/guru-mandal/Orvi-Player-Pro/blob/master/LICENSE-ORVI.md"
            target="_blank"
            rel="noopener noreferrer"
            className="text-sm text-muted-foreground hover:text-primary transition-colors"
          >
            Orvi Player Pro • Apache 2.0 License
          </a>
        </div>
      </div>
    </footer>
  );
}
