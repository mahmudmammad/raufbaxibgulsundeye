import { AnswerResponse } from "@/lib/api";
import CitationCard from "./CitationCard";

const badge: Record<AnswerResponse["confidence"], { cls: string; icon: string }> = {
  HIGH: {
    cls: "bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200 dark:bg-emerald-900/30 dark:text-emerald-400 dark:ring-emerald-800",
    icon: "●",
  },
  MEDIUM: {
    cls: "bg-amber-50 text-amber-700 ring-1 ring-amber-200 dark:bg-amber-900/30 dark:text-amber-400 dark:ring-amber-800",
    icon: "◐",
  },
  LOW: {
    cls: "bg-red-50 text-red-700 ring-1 ring-red-200 dark:bg-red-900/30 dark:text-red-400 dark:ring-red-800",
    icon: "○",
  },
};

const label: Record<AnswerResponse["confidence"], string> = {
  HIGH: "Yüksək etibarlılıq",
  MEDIUM: "Orta etibarlılıq",
  LOW: "Aşağı etibarlılıq",
};

export default function AnswerDisplay({ answer }: { answer: AnswerResponse }) {
  const b = badge[answer.confidence];
  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <span className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-medium ${b.cls}`}>
          <span className="text-[10px]">{b.icon}</span>
          {label[answer.confidence]}
        </span>
      </div>

      <div className="rounded-xl border border-slate-100 bg-slate-50 px-5 py-4 dark:border-slate-800 dark:bg-slate-800/50">
        <p className="whitespace-pre-wrap text-base leading-8 text-slate-800 dark:text-slate-200">
          {answer.answer}
        </p>
      </div>

      {answer.limitations && (
        <div className="flex gap-3 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 dark:border-amber-800/50 dark:bg-amber-900/20">
          <svg className="mt-0.5 h-4 w-4 shrink-0 text-amber-500" viewBox="0 0 20 20" fill="currentColor">
            <path fillRule="evenodd" d="M8.485 2.495c.673-1.167 2.357-1.167 3.03 0l6.28 10.875c.673 1.167-.17 2.625-1.516 2.625H3.72c-1.347 0-2.189-1.458-1.515-2.625L8.485 2.495zM10 5a.75.75 0 01.75.75v3.5a.75.75 0 01-1.5 0v-3.5A.75.75 0 0110 5zm0 9a1 1 0 100-2 1 1 0 000 2z" clipRule="evenodd" />
          </svg>
          <p className="text-sm text-amber-700 dark:text-amber-400">{answer.limitations}</p>
        </div>
      )}

      {answer.citations.length > 0 && (
        <div className="flex flex-col gap-3">
          <div className="flex items-center gap-2">
            <div className="h-px flex-1 bg-slate-200 dark:bg-slate-700" />
            <h3 className="text-xs font-semibold uppercase tracking-widest text-slate-400 dark:text-slate-500">
              İstinad edilən maddələr
            </h3>
            <div className="h-px flex-1 bg-slate-200 dark:bg-slate-700" />
          </div>
          {answer.citations.map((c) => (
            <CitationCard key={c.articleId} citation={c} />
          ))}
        </div>
      )}
    </div>
  );
}
