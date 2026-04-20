import AskForm from "@/components/AskForm";

export default function HomePage() {
  return (
    <main className="mx-auto w-full max-w-3xl px-5 py-14">
      {/* Hero */}
      <div className="mb-12 text-center">
        <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-medium text-indigo-700 dark:border-indigo-800 dark:bg-indigo-900/30 dark:text-indigo-300">
          <span className="h-1.5 w-1.5 rounded-full bg-indigo-500" />
          Azərbaycan Qanunvericiliyi
        </div>
        <h1 className="text-4xl font-bold tracking-tight text-slate-900 dark:text-white sm:text-5xl">
          Hüquqi Sualınızı Soruşun
        </h1>
        <p className="mt-4 text-lg text-slate-500 dark:text-slate-400">
          Hər cavab real qanun maddələri ilə əsaslandırılır.
        </p>
      </div>

      {/* Ask form card */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <AskForm />
      </div>

      {/* Disclaimer */}
      <p className="mt-6 text-center text-xs text-slate-400 dark:text-slate-600">
        Bu sistem hüquqi məlumat verir, hüquqi məsləhət deyil. Mühüm qərarlarda
        peşəkar hüquqşünasa müraciət edin.
      </p>
    </main>
  );
}
