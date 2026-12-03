import "server-only";

import { redirect } from "next/navigation";
import { getAccessToken } from "@/lib/auth/session";
import { getDocuments } from "@/lib/documents/data";
import { getConversation, listConversations } from "./backend";
import type {
  ConversationDetail,
  ConversationSummary,
  DocumentOption,
} from "./types";

async function requireAccessToken() {
  const accessToken = await getAccessToken();
  if (!accessToken) redirect("/login");
  return accessToken;
}

/** Returns the signed-in user's conversations, or null if they could not be loaded. */
export async function getConversations(): Promise<
  ConversationSummary[] | null
> {
  const result = await listConversations(await requireAccessToken());
  if (!result.ok) {
    if (result.status === 401) redirect("/login");
    return null;
  }
  return result.data;
}

export async function getConversationOrNull(
  id: string,
): Promise<ConversationDetail | null> {
  const result = await getConversation(await requireAccessToken(), id);
  if (!result.ok) {
    if (result.status === 401) redirect("/login");
    return null;
  }
  return result.data;
}

/** Documents that are ready to be searched. */
export async function getReadyDocuments(): Promise<DocumentOption[]> {
  const documents = await getDocuments();
  return (documents ?? [])
    .filter((document) => document.status === "READY")
    .map((document) => ({
      id: document.id,
      filename: document.filename,
      pageCount: document.pageCount,
    }));
}
