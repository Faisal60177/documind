"use client";

import { useEffect, useRef, useState } from "react";
import { ChevronDownIcon, FileIcon } from "@/components/chat/icons";
import type { DocumentOption } from "@/lib/chat/types";

type Props = {
  documents: DocumentOption[];
  selectedIds: string[];
  onChange: (ids: string[]) => void;
};

export function DocumentSelector({ documents, selectedIds, onChange }: Props) {
  const [open, setOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    function onPointerDown(event: PointerEvent) {
      if (!containerRef.current?.contains(event.target as Node)) setOpen(false);
    }
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") setOpen(false);
    }
    document.addEventListener("pointerdown", onPointerDown);
    document.addEventListener("keydown", onKeyDown);
    return () => {
      document.removeEventListener("pointerdown", onPointerDown);
      document.removeEventListener("keydown", onKeyDown);
    };
  }, [open]);

  const empty = documents.length === 0;
  const label = empty
    ? "No documents"
    : selectedIds.length === 0
      ? "All documents"
      : `${selectedIds.length} selected`;

  function toggle(id: string) {
    onChange(
      selectedIds.includes(id)
        ? selectedIds.filter((selected) => selected !== id)
        : [...selectedIds, id],
    );
  }

  return (
    <div ref={containerRef} className="relative">
      <button
        type="button"
        disabled={empty}
        aria-haspopup="dialog"
        aria-expanded={open}
        onClick={() => setOpen((current) => !current)}
        className="hover:bg-accent text-muted-foreground flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-sm disabled:opacity-50"
      >
        <FileIcon className="size-4" />
        <span>{label}</span>
        <ChevronDownIcon className="size-4" />
      </button>

      {open ? (
        <div
          role="dialog"
          aria-label="Choose documents to search"
          className="bg-background absolute bottom-full left-0 z-20 mb-2 w-72 rounded-xl border p-2 shadow-lg"
        >
          <p className="text-muted-foreground px-2 py-1 text-xs font-medium tracking-wide uppercase">
            Search in
          </p>
          <label className="hover:bg-accent flex cursor-pointer items-center gap-2 rounded-lg px-2 py-1.5 text-sm">
            <input
              type="checkbox"
              className="accent-primary"
              checked={selectedIds.length === 0}
              onChange={() => onChange([])}
            />
            <span className="font-medium">All documents</span>
          </label>
          <ul className="max-h-56 overflow-y-auto">
            {documents.map((document) => (
              <li key={document.id}>
                <label className="hover:bg-accent flex cursor-pointer items-center gap-2 rounded-lg px-2 py-1.5 text-sm">
                  <input
                    type="checkbox"
                    className="accent-primary"
                    checked={selectedIds.includes(document.id)}
                    onChange={() => toggle(document.id)}
                  />
                  <span className="min-w-0 flex-1 truncate">
                    {document.filename}
                  </span>
                  {document.pageCount ? (
                    <span className="text-muted-foreground shrink-0 text-xs">
                      {document.pageCount} p.
                    </span>
                  ) : null}
                </label>
              </li>
            ))}
          </ul>
        </div>
      ) : null}
    </div>
  );
}
