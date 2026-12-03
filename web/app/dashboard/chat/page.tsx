import type { Metadata } from "next";
import { Suspense } from "react";
import { ChatSkeleton } from "@/components/chat/chat-skeleton";
import { ChatView } from "@/components/chat/chat-view";
import { getReadyDocuments } from "@/lib/chat/data";

export const metadata: Metadata = { title: "Chat · DocuMind" };

async function NewChat() {
  const documents = await getReadyDocuments();
  return <ChatView initialMessages={[]} documents={documents} />;
}

export default function NewChatPage() {
  return (
    <Suspense fallback={<ChatSkeleton />}>
      <NewChat />
    </Suspense>
  );
}
