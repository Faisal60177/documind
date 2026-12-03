"use client";

import { useEffect, useState } from "react";
import { ConversationItem } from "@/components/chat/conversation-item";
import {
  CONVERSATION_EVENT,
  type ConversationEventDetail,
} from "@/lib/chat/events";
import type { ConversationSummary } from "@/lib/chat/types";

export function ConversationList({
  initial,
}: {
  initial: ConversationSummary[];
}) {
  const [items, setItems] = useState(initial);

  // New and updated chats move to the top without waiting for a page refresh.
  useEffect(() => {
    function onEvent(event: Event) {
      const { type, conversation } = (
        event as CustomEvent<ConversationEventDetail>
      ).detail;
      if (type !== "upsert") return;
      setItems((current) => [
        conversation,
        ...current.filter((item) => item.id !== conversation.id),
      ]);
    }
    window.addEventListener(CONVERSATION_EVENT, onEvent);
    return () => window.removeEventListener(CONVERSATION_EVENT, onEvent);
  }, []);

  if (items.length === 0) {
    return (
      <p className="text-muted-foreground px-3 py-2 text-sm">
        No conversations yet.
      </p>
    );
  }

  return (
    <ul className="grid gap-0.5">
      {items.map((conversation) => (
        <ConversationItem
          key={conversation.id}
          conversation={conversation}
          onRenamed={(id, title) =>
            setItems((current) =>
              current.map((item) =>
                item.id === id ? { ...item, title } : item,
              ),
            )
          }
          onDeleted={(id) =>
            setItems((current) => current.filter((item) => item.id !== id))
          }
        />
      ))}
    </ul>
  );
}
