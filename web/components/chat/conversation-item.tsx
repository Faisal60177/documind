"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState, useTransition } from "react";
import { PencilIcon, TrashIcon } from "@/components/chat/icons";
import {
  deleteConversationAction,
  renameConversationAction,
} from "@/lib/chat/actions";
import type { ConversationSummary } from "@/lib/chat/types";

type Props = {
  conversation: ConversationSummary;
  onRenamed: (id: string, title: string) => void;
  onDeleted: (id: string) => void;
};

export function ConversationItem({
  conversation,
  onRenamed,
  onDeleted,
}: Props) {
  const pathname = usePathname();
  const router = useRouter();
  const active = pathname === `/dashboard/chat/${conversation.id}`;
  const [editing, setEditing] = useState(false);
  const [draft, setDraft] = useState(conversation.title);
  const [error, setError] = useState<string>();
  const [pending, startTransition] = useTransition();

  function startEditing() {
    setDraft(conversation.title);
    setError(undefined);
    setEditing(true);
  }

  function commitRename() {
    const title = draft.trim();
    setEditing(false);
    if (!title || title === conversation.title) return;

    const previous = conversation.title;
    onRenamed(conversation.id, title);
    startTransition(async () => {
      const result = await renameConversationAction(conversation.id, title);
      if (!result.ok) {
        onRenamed(conversation.id, previous);
        setError(result.error);
      }
    });
  }

  function remove() {
    if (
      !window.confirm(`Delete "${conversation.title}"? This cannot be undone.`)
    )
      return;
    onDeleted(conversation.id);
    startTransition(async () => {
      await deleteConversationAction(conversation.id);
      if (active) router.push("/dashboard/chat");
    });
  }

  return (
    <li className={`group relative ${pending ? "opacity-60" : ""}`}>
      {editing ? (
        <form
          onSubmit={(event) => {
            event.preventDefault();
            commitRename();
          }}
        >
          <input
            autoFocus
            value={draft}
            maxLength={200}
            aria-label="Conversation title"
            onChange={(event) => setDraft(event.target.value)}
            onBlur={commitRename}
            onKeyDown={(event) => {
              if (event.key === "Escape") setEditing(false);
            }}
            className="bg-background w-full rounded-lg border px-3 py-2 text-sm outline-none"
          />
        </form>
      ) : (
        <>
          <Link
            href={`/dashboard/chat/${conversation.id}`}
            aria-current={active ? "page" : undefined}
            className={`block truncate rounded-lg py-2 pr-16 pl-3 text-sm ${
              active
                ? "bg-accent text-accent-foreground font-medium"
                : "hover:bg-accent/60"
            }`}
          >
            {conversation.title}
          </Link>
          <div className="absolute top-1/2 right-1 flex -translate-y-1/2 gap-0.5 md:opacity-0 md:group-hover:opacity-100 md:focus-within:opacity-100">
            <button
              type="button"
              onClick={startEditing}
              aria-label="Rename conversation"
              className="text-muted-foreground hover:bg-background hover:text-foreground rounded-md p-1.5"
            >
              <PencilIcon className="size-4" />
            </button>
            <button
              type="button"
              onClick={remove}
              aria-label="Delete conversation"
              className="text-muted-foreground hover:bg-background hover:text-destructive rounded-md p-1.5"
            >
              <TrashIcon className="size-4" />
            </button>
          </div>
        </>
      )}
      {error ? (
        <p className="text-destructive px-3 pb-1 text-xs">{error}</p>
      ) : null}
    </li>
  );
}
