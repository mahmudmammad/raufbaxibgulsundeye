import { getLaws, Law } from "@/lib/api";

export default async function LawsPage() {
  let laws: Law[] = [];
  try {
    laws = await getLaws();
  } catch {
    // backend may be unreachable; show empty state
  }

  return (
    <main className="mx-auto w-full max-w-2xl px-5 py-14">
      <div className="mb-8">
        <h1 className="text-3xl font-bold tracking-tight text-slate-900 dark:text-white">
          İndeksə alınmış qanunlar
        </h1>
        <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">
          {laws.length > 0 ? `${laws.length} qanun mövcuddur` : "Qanunlar yüklənir..."}
        </p>
      </div>

      <div className="flex flex-col gap-2.5">
        {laws.map((law) => (
          <div
            key={law.id}
            className="group rounded-xl border border-slate-200 bg-white p-4 transition hover:border-indigo-200 hover:shadow-sm dark:border-slate-800 dark:bg-slate-900 dark:hover:border-indigo-700"
          >
            <div className="flex items-start justify-between gap-4">
              <div className="min-w-0">
                <p className="font-medium text-slate-900 dark:text-white">
                  {law.nameAz}
                </p>
                <p className="mt-1 text-sm text-slate-400 dark:text-slate-500">
                  Qüvvəyə minib: {law.enactedAt}
                </p>
              </div>
              <a
                href={law.sourceUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="shrink-0 rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-medium text-slate-500 transition hover:border-indigo-300 hover:bg-indigo-50 hover:text-indigo-600 dark:border-slate-700 dark:hover:border-indigo-700 dark:hover:bg-indigo-900/30 dark:hover:text-indigo-400"
              >
                mənbə →
              </a>
            </div>
          </div>
        ))}

        {laws.length === 0 && (
          <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-slate-200 py-16 text-center dark:border-slate-800">
            <svg className="h-8 w-8 text-slate-300 dark:text-slate-700" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5">
              <path strokeLinecap="round" strokeLinejoin="round" d="M19.5 14.25v-2.625a3.375 3.375 0 00-3.375-3.375h-1.5A1.125 1.125 0 0113.5 7.125v-1.5a3.375 3.375 0 00-3.375-3.375H8.25m0 12.75h7.5m-7.5 3H12M10.5 2.25H5.625c-.621 0-1.125.504-1.125 1.125v17.25c0 .621.504 1.125 1.125 1.125h12.75c.621 0 1.125-.504 1.125-1.125V11.25a9 9 0 00-9-9z" />
            </svg>
            <p className="text-sm text-slate-400 dark:text-slate-600">
              Hələ heç bir qanun indeksə alınmayıb.
            </p>
          </div>
        )}
      </div>
    </main>
  );
}
