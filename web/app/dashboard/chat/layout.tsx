import { Suspense } from "react";
import { ChatShell } from "@/components/chat/chat-shell";
import { HistorySidebar } from "@/components/chat/history-sidebar";

function SidebarSkeleton() {
  return (
    <div className="grid gap-2 p-3" aria-busy="true">
      <div className="bg-muted h-9 animate-pulse rounded-lg" />
      <div className="bg-muted h-8 animate-pulse rounded-lg" />
      <div className="bg-muted h-8 animate-pulse rounded-lg" />
    </div>
  );
}

export default function ChatLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <ChatShell
      sidebar={
        <Suspense fallback={<SidebarSkeleton />}>
          <HistorySidebar />
        </Suspense>
      }
    >
      {children}
    </ChatShell>
  );
}
