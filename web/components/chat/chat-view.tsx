"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { ChatInput } from "@/components/chat/chat-input";
import { EmptyState } from "@/components/chat/empty-state";
import { ChevronDownIcon } from "@/components/chat/icons";
import { MessageList } from "@/components/chat/message-list";
import { announceConversation } from "@/lib/chat/events";
import { readStreamEvents } from "@/lib/chat/sse";
import type { ChatMessage, DocumentOption, MessageDto } from "@/lib/chat/types";

type Props = {
  conversationId?: string;
  title?: string;
  initialMessages: MessageDto[];
  documents: DocumentOption[];
};

class ChatRequestError extends Error {}

async function describeFailure(response: Response): Promise<string> {
  const problem = (await response.json().catch(() => ({}))) as {
    detail?: string;
    errors?: Record<string, string>;
  };
  return (
    Object.values(problem.errors ?? {})[0] ??
    problem.detail ??
    "Something went wrong. Please try again."
  );
}

export function ChatView({
  conversationId: initialId,
  title: initialTitle,
  initialMessages,
  documents,
}: Props) {
  const router = useRouter();
  const [messages, setMessages] = useState<ChatMessage[]>(() =>
    initialMessages.map((message) => ({ ...message, key: message.id })),
  );
  const [conversationId, setConversationId] = useState(initialId);
  const [title, setTitle] = useState(initialTitle);
  const [draft, setDraft] = useState("");
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [streaming, setStreaming] = useState(false);
  const [error, setError] = useState<string>();
  const [showJump, setShowJump] = useState(false);

  const abortRef = useRef<AbortController | null>(null);
  const scrollRef = useRef<HTMLDivElement>(null);
  const endRef = useRef<HTMLDivElement>(null);
  const stickRef = useRef(true);

  // Stop an answer that is still streaming when the user leaves the page.
  useEffect(() => {
    return () => abortRef.current?.abort();
  }, []);

  // Follow new text, unless the user has scrolled up to read.
  useEffect(() => {
    if (stickRef.current) endRef.current?.scrollIntoView({ block: "end" });
  }, [messages]);

  function handleScroll() {
    const element = scrollRef.current;
    if (!element) return;
    const nearBottom =
      element.scrollHeight - element.scrollTop - element.clientHeight < 96;
    stickRef.current = nearBottom;
    setShowJump(!nearBottom);
  }

  function jumpToLatest() {
    stickRef.current = true;
    endRef.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }

  async function send(text: string) {
    const question = text.trim();
    if (!question || streaming) return;

    const userKey = `user-${crypto.randomUUID()}`;
    const assistantKey = `assistant-${crypto.randomUUID()}`;
    const now = new Date().toISOString();
    const controller = new AbortController();
    abortRef.current = controller;
    stickRef.current = true;
    let received = "";

    setError(undefined);
    setDraft("");
    setStreaming(true);
    setMessages((current) => [
      ...current,
      {
        key: userKey,
        id: userKey,
        role: "USER",
        content: question,
        status: "COMPLETE",
        sources: [],
        createdAt: now,
      },
      {
        key: assistantKey,
        id: assistantKey,
        role: "ASSISTANT",
        content: "",
        status: "STREAMING",
        sources: [],
        createdAt: now,
      },
    ]);

    const patchAssistant = (patch: Partial<ChatMessage>) =>
      setMessages((current) =>
        current.map((message) =>
          message.key === assistantKey ? { ...message, ...patch } : message,
        ),
      );
    const discardTurn = () =>
      setMessages((current) =>
        current.filter(
          (message) => message.key !== userKey && message.key !== assistantKey,
        ),
      );

    try {
      const response = await fetch("/api/chat", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          conversationId,
          message: question,
          documentIds: selectedIds,
        }),
        signal: controller.signal,
      });
      if (response.status === 401) {
        router.push("/login");
        return;
      }
      if (!response.ok)
        throw new ChatRequestError(await describeFailure(response));

      let finished = false;
      for await (const event of readStreamEvents(response)) {
        if (event.type === "meta") {
          setConversationId(event.conversationId);
          setTitle(event.title);
          if (event.created) {
            // Show the chat's own address without reloading the page.
            window.history.replaceState(
              null,
              "",
              `/dashboard/chat/${event.conversationId}`,
            );
          }
          announceConversation({
            id: event.conversationId,
            title: event.title,
            createdAt: now,
            updatedAt: now,
          });
        } else if (event.type === "token") {
          received += event.text;
          patchAssistant({ content: received });
        } else if (event.type === "done") {
          finished = true;
          patchAssistant({
            id: event.messageId,
            content: event.content,
            status: event.status,
            sources: event.sources,
            provider: event.provider ?? undefined,
            createdAt: event.createdAt,
          });
        } else if (event.type === "error") {
          throw new ChatRequestError(event.message);
        }
      }
      if (!finished) {
        throw new ChatRequestError(
          "The connection was interrupted. Please try again.",
        );
      }
    } catch (failure) {
      const stoppedByUser =
        failure instanceof DOMException && failure.name === "AbortError";
      if (received === "") {
        // Nothing was shown, and the server removed the turn: put the question back.
        discardTurn();
        setDraft(question);
      } else {
        patchAssistant({ status: "STOPPED" });
      }
      if (!stoppedByUser) {
        setError(
          failure instanceof ChatRequestError
            ? failure.message
            : "The connection was lost. Please try again.",
        );
      }
    } finally {
      abortRef.current = null;
      setStreaming(false);
    }
  }

  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <header className="hidden h-12 shrink-0 items-center border-b px-4 md:flex">
        <h1 className="truncate text-sm font-medium">{title ?? "New chat"}</h1>
      </header>

      <div className="relative flex min-h-0 flex-1 flex-col">
        <div
          ref={scrollRef}
          onScroll={handleScroll}
          className="flex min-h-0 flex-1 flex-col overflow-y-auto"
        >
          {messages.length === 0 ? (
            <EmptyState
              hasDocuments={documents.length > 0}
              onPick={(text) => void send(text)}
            />
          ) : (
            <MessageList messages={messages} streaming={streaming} />
          )}
          <div ref={endRef} />
        </div>
        {showJump ? (
          <button
            type="button"
            onClick={jumpToLatest}
            aria-label="Jump to the latest message"
            className="bg-background hover:bg-accent absolute bottom-3 left-1/2 -translate-x-1/2 rounded-full border p-2 shadow-md"
          >
            <ChevronDownIcon className="size-4" />
          </button>
        ) : null}
      </div>

      {error ? (
        <p
          role="alert"
          className="text-destructive mx-auto w-full max-w-3xl shrink-0 px-4 pb-2 text-sm"
        >
          {error}
        </p>
      ) : null}

      <ChatInput
        value={draft}
        onChange={setDraft}
        onSend={() => void send(draft)}
        onStop={() => abortRef.current?.abort()}
        streaming={streaming}
        documents={documents}
        selectedIds={selectedIds}
        onSelectedChange={setSelectedIds}
      />
    </div>
  );
}
