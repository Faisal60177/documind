import type { NextRequest } from "next/server";
import { getAccessToken } from "@/lib/auth/session";

function problem(detail: string, status: number) {
  return Response.json({ detail }, { status });
}

/**
 * Streams a chat reply from the Spring Boot API to the browser. The access token stays on the
 * server. If the browser disconnects (the Stop button), the upstream request is cancelled too.
 */
export async function POST(request: NextRequest) {
  const baseUrl = process.env.API_BASE_URL;
  if (!baseUrl) return problem("The API address is not configured.", 500);

  const accessToken = await getAccessToken();
  if (!accessToken) return problem("Please sign in again.", 401);

  let upstream: Response;
  try {
    upstream = await fetch(`${baseUrl}/api/v1/chat/stream`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
        // Include the error types, or Spring cannot answer with a JSON error.
        Accept: "text/event-stream, application/problem+json, application/json",
      },
      body: await request.text(),
      signal: request.signal,
      cache: "no-store",
    });
  } catch {
    return problem("The service is unavailable. Please try again.", 503);
  }

  if (!upstream.ok || !upstream.body) {
    const body: unknown = await upstream.json().catch(() => ({}));
    return Response.json(body, { status: upstream.status });
  }

  return new Response(upstream.body, {
    headers: {
      "Content-Type": "text/event-stream; charset=utf-8",
      "Cache-Control": "no-cache, no-transform",
      "X-Accel-Buffering": "no",
    },
  });
}
