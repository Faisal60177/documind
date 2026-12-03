import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { ChatSkeleton } from "@/components/chat/chat-skeleton";
import { ChatView } from "@/components/chat/chat-view";
import { getConversationOrNull, getReadyDocuments } from "@/lib/chat/data";

export const metadata: Metadata = { title: "Chat · DocuMind" };

async function ConversationContent({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const [conversation, documents] = await Promise.all([
    getConversationOrNull(id),
    getReadyDocuments(),
  ]);
  if (!conversation) notFound();

  return (
    <ChatView
      conversationId={conversation.id}
      title={conversation.title}
      initialMessages={conversation.messages}
      documents={documents}
    />
  );
}

export default function ConversationPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  return (
    <Suspense fallback={<ChatSkeleton />}>
      <ConversationContent params={params} />
    </Suspense>
  );
}
