export type Mode = "TITLE" | "AUTHOR" | "ISBN";
export interface Candidate {
  workId: string;
  editionId: string | null;
  title: string;
  authors: string[];
  firstPublishYear: number | null;
  editionCount: number | null;
  publicationDate: string | null;
}
export interface SearchResult {
  retrievedAt?: string;
  results: Candidate[];
  total: number;
  page: number;
  size: number;
}
export interface Edition {
  editionId: string;
  title: string;
  publicationDate: string | null;
  languages: string[];
  publishers: string[];
  isbn13: string[];
  retrievedAt: string;
}
export interface Book {
  contentType?: "BOOK";
  id: string;
  workId: string;
  title: string;
  firstPublication: string | null;
  retrievedAt: string;
  authors: { authorId: string; name: string | null }[];
  editions: Edition[];
}
export interface Source {
  id: string;
  provider: string;
  externalId: string;
  url: string;
  retrievedAt: string;
  policy: string;
  evidence: { field: string; value: unknown; evidenceType: string }[];
}
export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
    public readonly retryAfter: number,
  ) {
    super(message);
  }
}
export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`/api/v1${path}`, {
    ...init,
    headers: {
      ...(init?.body
        ? { "Content-Type": "application/json", "X-ShapShan-Guest": "1" }
        : {}),
      ...init?.headers,
    },
  });
  if (!response.ok) {
    const problem: { detail?: string } = await response
      .json()
      .catch(() => ({}));
    throw new ApiError(
      problem.detail || "The service is unavailable. Please try again.",
      response.status,
      Number(response.headers.get("Retry-After")) || 0,
    );
  }
  return response.json() as Promise<T>;
}
