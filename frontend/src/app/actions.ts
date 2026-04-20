"use server";

import { askQuestion, AnswerResponse } from "@/lib/api";

export type AskResult = AnswerResponse | { error: string };

export async function submitQuestion(
  _prev: AskResult | null,
  formData: FormData
): Promise<AskResult> {
  const question = (formData.get("question") as string)?.trim();
  if (!question) return { error: "Zəhmət olmasa sual daxil edin." };
  try {
    return await askQuestion(question);
  } catch {
    return { error: "Cavab alınmadı. Yenidən cəhd edin." };
  }
}
