import { MessageBubble } from "@/components/chat/message-bubble";
import type { ChatMessage } from "@/lib/chat/types";

export function MessageList({
  messages,
  streaming,
}: {
  messages: ChatMessage[];
  streaming: boolean;
}) {
  return (
    <div
      role="log"
      aria-live="polite"
      aria-busy={streaming}
      className="mx-auto flex w-full max-w-3xl flex-col gap-6 px-4 py-6"
    >
      {messages.map((message) => (
        <MessageBubble key={message.key} message={message} />
      ))}
    </div>
  );
}
