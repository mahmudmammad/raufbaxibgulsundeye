import Link from "next/link";
import { Citation } from "@/lib/api";

export default function CitationCard({ citation }: { citation: Citation }) {
  return (
    <div className="group rounded-xl border border-slate-200 bg-white p-4 transition hover:border-indigo-200 hover:shadow-sm dark:border-slate-700 dark:bg-slate-800 dark:hover:border-indigo-700">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <p className="truncate text-xs text-slate-400 dark:text-slate-500">
            {citation.lawName}
          </p>
          <p className="mt-0.5 text-sm font-semibold text-slate-900 dark:text-white">
            Maddə {citation.articleNumber}
          </p>
        </div>
        <Link
          href={`/articles/${citation.articleId}`}
          className="shrink-0 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-500 transition hover:border-indigo-300 hover:bg-indigo-50 hover:text-indigo-600 dark:border-slate-600 dark:hover:border-indigo-700 dark:hover:bg-indigo-900/30 dark:hover:text-indigo-400"
        >
          tam mətn →
        </Link>
      </div>
      {citation.quotedSpan && (
        <blockquote className="mt-3 rounded-r-lg border-l-2 border-indigo-300 bg-indigo-50/50 py-1.5 pl-3 pr-2 text-sm italic text-slate-600 dark:border-indigo-700 dark:bg-indigo-900/20 dark:text-slate-400">
          &ldquo;{citation.quotedSpan}&rdquo;
        </blockquote>
      )}
    </div>
  );
}
