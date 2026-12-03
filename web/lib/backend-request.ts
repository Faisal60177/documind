import "server-only";

import type { BackendResult, ProblemDetail } from "@/lib/auth/types";

type RequestOptions = { method?: string; json?: unknown };

/** Calls the Spring Boot API with the user's access token. */
export async function backendRequest<T>(
  path: string,
  accessToken: string,
  options: RequestOptions = {},
): Promise<BackendResult<T>> {
  const baseUrl = process.env.API_BASE_URL;
  if (!baseUrl) {
    return {
      ok: false,
      status: 500,
      problem: { detail: "The API address is not configured." },
    };
  }

  const headers: Record<string, string> = {
    Authorization: `Bearer ${accessToken}`,
  };
  if (options.json !== undefined) headers["Content-Type"] = "application/json";

  try {
    const res = await fetch(`${baseUrl}/api/v1${path}`, {
      method: options.method ?? "GET",
      headers,
      body:
        options.json === undefined ? undefined : JSON.stringify(options.json),
      cache: "no-store",
    });

    if (res.status === 204) return { ok: true, data: undefined as T };

    const json: unknown = await res.json().catch(() => ({}));
    if (res.ok) return { ok: true, data: json as T };
    return { ok: false, status: res.status, problem: json as ProblemDetail };
  } catch {
    return {
      ok: false,
      status: 503,
      problem: { detail: "The service is unavailable. Please try again." },
    };
  }
}
