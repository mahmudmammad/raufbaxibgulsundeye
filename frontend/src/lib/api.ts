const API_BASE = process.env.API_URL ?? "http://localhost:8080";

export interface Citation {
  lawName: string;
  articleNumber: string;
  articleId: string;
  quotedSpan: string;
}

export interface AnswerResponse {
  answer: string;
  citations: Citation[];
  confidence: "HIGH" | "MEDIUM" | "LOW";
  limitations?: string;
}

export interface Law {
  id: string;
  nameAz: string;
  nameRu?: string;
  nameEn?: string;
  shortName: string;
  sourceUrl: string;
  enactedAt: string;
  lastIngestedAt: string;
}

export interface Article {
  id: string;
  lawId: string;
  lawNameAz: string;
  articleNumber: string;
  titleAz?: string;
  bodyAz: string;
  sourceUrl: string;
  enactedAt: string;
}

export async function askQuestion(question: string): Promise<AnswerResponse> {
  const res = await fetch(`${API_BASE}/api/v1/ask`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ question }),
    cache: "no-store",
  });
  if (!res.ok) throw new Error(`API error ${res.status}`);
  return res.json();
}

export async function getLaws(): Promise<Law[]> {
  const res = await fetch(`${API_BASE}/api/v1/laws`, { cache: "no-store" });
  if (!res.ok) throw new Error(`API error ${res.status}`);
  return res.json();
}

export async function getArticle(id: string): Promise<Article> {
  const res = await fetch(`${API_BASE}/api/v1/articles/${id}`, {
    cache: "no-store",
  });
  if (!res.ok) throw new Error(`API error ${res.status}`);
  return res.json();
}
