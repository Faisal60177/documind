import type { ConversationSummary } from "./types";

export const CONVERSATION_EVENT = "documind:conversation";

export type ConversationEventDetail = {
  type: "upsert";
  conversation: ConversationSummary;
};

/** Tells the history sidebar about a new or updated conversation without a page refresh. */
export function announceConversation(conversation: ConversationSummary) {
  window.dispatchEvent(
    new CustomEvent<ConversationEventDetail>(CONVERSATION_EVENT, {
      detail: { type: "upsert", conversation },
    }),
  );
}
