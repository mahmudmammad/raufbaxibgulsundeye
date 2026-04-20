import type { Metadata } from "next";
import { Geist } from "next/font/google";
import Link from "next/link";
import "./globals.css";

const geist = Geist({ subsets: ["latin"], variable: "--font-geist-sans" });

export const metadata: Metadata = {
  title: "LegalAZ — Hüquqi Sual-Cavab",
  description: "Azərbaycan qanunvericiliyinə əsaslanan hüquqi sual-cavab sistemi",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="az" className={`${geist.variable} h-full antialiased`}>
      <body className="min-h-full bg-slate-50 text-slate-900 dark:bg-slate-950 dark:text-slate-100">
        <nav className="sticky top-0 z-10 border-b border-slate-200/80 bg-white/80 backdrop-blur dark:border-slate-800/80 dark:bg-slate-950/80">
          <div className="mx-auto flex max-w-3xl items-center justify-between px-5 py-3.5">
            <Link href="/" className="flex items-center gap-2">
              <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-600 text-xs font-bold text-white">
                AZ
              </span>
              <span className="font-semibold tracking-tight text-slate-900 dark:text-white">
                LegalAZ
              </span>
            </Link>
            <Link
              href="/laws"
              className="rounded-full px-3 py-1.5 text-sm font-medium text-slate-500 transition hover:bg-slate-100 hover:text-slate-900 dark:hover:bg-slate-800 dark:hover:text-white"
            >
              Qanunlar
            </Link>
          </div>
        </nav>
        {children}
      </body>
    </html>
  );
}
