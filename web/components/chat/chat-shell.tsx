"use client";

import { useState, type ReactNode } from "react";
import { MenuIcon } from "@/components/chat/icons";

export function ChatShell({
  sidebar,
  children,
}: {
  sidebar: ReactNode;
  children: ReactNode;
}) {
  const [open, setOpen] = useState(false);

  return (
    <div className="flex h-dvh overflow-hidden">
      {open ? (
        <div
          className="fixed inset-0 z-30 bg-black/40 md:hidden"
          onClick={() => setOpen(false)}
          aria-hidden="true"
        />
      ) : null}
      <aside
        className={`bg-background fixed inset-y-0 left-0 z-40 w-72 shrink-0 border-r transition-transform duration-200 md:static md:translate-x-0 ${
          open ? "translate-x-0" : "-translate-x-full"
        }`}
        onClick={(event) => {
          // Close the drawer on mobile after choosing a conversation.
          if ((event.target as HTMLElement).closest("a")) setOpen(false);
        }}
      >
        {sidebar}
      </aside>
      <div className="flex min-w-0 flex-1 flex-col">
        <div className="flex h-12 shrink-0 items-center gap-2 border-b px-3 md:hidden">
          <button
            type="button"
            aria-label="Open conversations"
            onClick={() => setOpen(true)}
            className="hover:bg-accent rounded-md p-2"
          >
            <MenuIcon />
          </button>
          <span className="text-sm font-semibold">DocuMind</span>
        </div>
        {children}
      </div>
    </div>
  );
}
