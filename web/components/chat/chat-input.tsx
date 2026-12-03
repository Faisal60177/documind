"use client";

import { useEffect, useRef, type KeyboardEvent } from "react";
import { DocumentSelector } from "@/components/chat/document-selector";
import { SendIcon, StopIcon } from "@/components/chat/icons";
import { Button } from "@/components/ui/button";
import type { DocumentOption } from "@/lib/chat/types";

type Props = {
  value: string;
  onChange: (value: string) => void;
  onSend: () => void;
  onStop: () => void;
  streaming: boolean;
  documents: DocumentOption[];
  selectedIds: string[];
  onSelectedChange: (ids: string[]) => void;
};

export function ChatInput({
  value,
  onChange,
  onSend,
  onStop,
  streaming,
  documents,
  selectedIds,
  onSelectedChange,
}: Props) {
  const textareaRef = useRef<HTMLTextAreaElement>(null);

  // Grow with the text, up to about eight lines.
  useEffect(() => {
    const element = textareaRef.current;
    if (!element) return;
    element.style.height = "auto";
    element.style.height = `${Math.min(element.scrollHeight, 200)}px`;
  }, [value]);

  function onKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    // Enter sends, Shift+Enter adds a line. Ignore Enter while an input method is composing text.
    if (
      event.key === "Enter" &&
      !event.shiftKey &&
      !event.nativeEvent.isComposing
    ) {
      event.preventDefault();
      if (!streaming && value.trim()) onSend();
    }
  }

  return (
    <div className="mx-auto w-full max-w-3xl shrink-0 px-4 pb-4">
      <div className="bg-background focus-within:ring-ring/40 rounded-2xl border shadow-sm focus-within:ring-2">
        <textarea
          ref={textareaRef}
          value={value}
          onChange={(event) => onChange(event.target.value)}
          onKeyDown={onKeyDown}
          rows={1}
          maxLength={2000}
          aria-label="Message"
          placeholder="Ask a question in English or Bangla…"
          className="placeholder:text-muted-foreground max-h-52 w-full resize-none bg-transparent px-4 pt-3 pb-2 outline-none"
        />
        <div className="flex items-center justify-between gap-2 px-2 pb-2">
          <DocumentSelector
            documents={documents}
            selectedIds={selectedIds}
            onChange={onSelectedChange}
          />
          {streaming ? (
            <Button
              type="button"
              size="icon"
              variant="outline"
              onClick={onStop}
              aria-label="Stop generating"
            >
              <StopIcon className="size-4" />
            </Button>
          ) : (
            <Button
              type="button"
              size="icon"
              onClick={onSend}
              disabled={!value.trim()}
              aria-label="Send message"
            >
              <SendIcon className="size-4" />
            </Button>
          )}
        </div>
      </div>
      <p className="text-muted-foreground mt-2 text-center text-xs">
        Answers come only from your documents. Check the sources.
      </p>
    </div>
  );
}
