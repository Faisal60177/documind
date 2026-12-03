import { backendRequest } from "@/lib/backend-request";
import type { ConversationDetail, ConversationSummary } from "./types";

export function listConversations(accessToken: string) {
  return backendRequest<ConversationSummary[]>("/conversations", accessToken);
}

export function getConversation(accessToken: string, id: string) {
  return backendRequest<ConversationDetail>(
    `/conversations/${encodeURIComponent(id)}`,
    accessToken,
  );
}

export function renameConversation(
  accessToken: string,
  id: string,
  title: string,
) {
  return backendRequest<ConversationSummary>(
    `/conversations/${encodeURIComponent(id)}`,
    accessToken,
    { method: "PATCH", json: { title } },
  );
}

export function deleteConversation(accessToken: string, id: string) {
  return backendRequest<void>(
    `/conversations/${encodeURIComponent(id)}`,
    accessToken,
    {
      method: "DELETE",
    },
  );
}
