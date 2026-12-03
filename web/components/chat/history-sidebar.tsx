import Link from "next/link";
import { ConversationList } from "@/components/chat/conversation-list";
import { PlusIcon } from "@/components/chat/icons";
import { buttonVariants } from "@/components/ui/button";
import { getConversations } from "@/lib/chat/data";

export async function HistorySidebar() {
  const conversations = await getConversations();
  // A new key makes the list adopt fresh server data after a refresh.
  const signature = (conversations ?? [])
    .map(
      (conversation) =>
        `${conversation.id}:${conversation.title}:${conversation.updatedAt}`,
    )
    .join("|");

  return (
    <div className="flex h-full flex-col">
      <div className="p-3">
        <Link
          href="/dashboard/chat"
          className={buttonVariants({
            className: "w-full justify-start gap-2",
          })}
        >
          <PlusIcon className="size-4" />
          New chat
        </Link>
      </div>
      <nav
        aria-label="Conversations"
        className="min-h-0 flex-1 overflow-y-auto px-2 pb-2"
      >
        {conversations === null ? (
          <p role="alert" className="text-destructive px-3 py-2 text-sm">
            Your conversations could not be loaded.
          </p>
        ) : (
          <ConversationList key={signature} initial={conversations} />
        )}
      </nav>
      <div className="text-muted-foreground flex gap-4 border-t p-3 text-sm">
        <Link href="/dashboard" className="hover:text-foreground">
          Dashboard
        </Link>
        <Link href="/dashboard/documents" className="hover:text-foreground">
          Documents
        </Link>
      </div>
    </div>
  );
}
