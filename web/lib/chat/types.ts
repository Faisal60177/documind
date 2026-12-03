import type { AskSource } from "@/lib/ask/types";

export type MessageStatus =
  "COMPLETE" | "NOT_FOUND" | "NO_DOCUMENTS" | "STOPPED";

/** A message as the API returns it. */
export type MessageDto = {
  id: string;
  role: "USER" | "ASSISTANT";
  content: string;
  status: MessageStatus;
  sources: AskSource[];
  createdAt: string;
};

/** A message in the chat window. Adds a stable key and the streaming state. */
export type ChatMessage = Omit<MessageDto, "status"> & {
  key: string;
  status: MessageStatus | "STREAMING";
  provider?: string;
};

export type ConversationSummary = {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
};

export type ConversationDetail = ConversationSummary & {
  messages: MessageDto[];
};

export type DocumentOption = {
  id: string;
  filename: string;
  pageCount: number | null;
};

export type StreamEvent =
  | {
      type: "meta";
      conversationId: string;
      userMessageId: string;
      title: string;
      created: boolean;
    }
  | { type: "token"; text: string }
  | {
      type: "done";
      messageId: string;
      status: MessageStatus;
      content: string;
      sources: AskSource[];
      provider: string | null;
      createdAt: string;
    }
  | { type: "error"; message: string };

export type ActionResult = { ok: true } | { ok: false; error: string };
