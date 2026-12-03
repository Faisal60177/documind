"use client";

import Link from "next/link";
import { useState, type MouseEvent } from "react";
import { CheckIcon, CopyIcon } from "@/components/chat/icons";
import type { ChatMessage, MessageStatus } from "@/lib/chat/types";

type Source = ChatMessage["sources"][number];

const CHIP =
  "bg-primary/10 text-primary inline-flex h-5 min-w-5 items-center justify-center rounded-full px-1.5 align-middle text-xs font-medium";

function pageLabel(source: Source) {
  return source.page === source.pageEnd
    ? `p. ${source.page}`
    : `pp. ${source.page}–${source.pageEnd}`;
}

function openSource(event: MouseEvent<HTMLAnchorElement>, id: string) {
  event.preventDefault();
  const item = document.getElementById(id);
  const details = item?.querySelector("details");
  if (details) details.open = true;
  item?.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

/** Shows [n] markers as links to their source. While streaming they are plain superscripts. */
function CitationText({
  text,
  anchor,
  interactive,
}: {
  text: string;
  anchor: string;
  interactive: boolean;
}) {
  return (
    <>
      {text.split(/(\[\d+\])/g).map((part, index) => {
        const match = /^\[(\d+)\]$/.exec(part);
        if (!match) return <span key={index}>{part}</span>;
        if (!interactive) {
          return (
            <sup key={index} className="text-muted-foreground mx-0.5">
              {match[1]}
            </sup>
          );
        }
        const target = `${anchor}-source-${match[1]}`;
        return (
          <a
            key={index}
            href={`#${target}`}
            onClick={(event) => openSource(event, target)}
            className={`${CHIP} hover:bg-primary/20 mx-0.5 no-underline`}
          >
            {match[1]}
          </a>
        );
      })}
    </>
  );
}

function SourceList({
  sources,
  anchor,
}: {
  sources: Source[];
  anchor: string;
}) {
  return (
    <div className="grid gap-2">
      <p className="text-muted-foreground text-xs font-medium tracking-wide uppercase">
        Sources
      </p>
      <ul className="grid gap-2">
        {sources.map((source) => (
          <li key={source.number} id={`${anchor}-source-${source.number}`}>
            <details className="rounded-lg border px-3 py-2">
              <summary className="flex cursor-pointer items-center gap-2 text-sm">
                <span className={CHIP}>{source.number}</span>
                <span className="min-w-0 flex-1 truncate font-medium">
                  {source.filename}
                </span>
                <span className="text-muted-foreground shrink-0">
                  {pageLabel(source)}
                </span>
              </summary>
              <blockquote className="text-muted-foreground mt-2 border-l-2 pl-3 text-sm whitespace-pre-wrap">
                {source.snippet}
              </blockquote>
            </details>
          </li>
        ))}
      </ul>
    </div>
  );
}

function TypingDots() {
  return (
    <div
      className="flex h-6 items-center gap-1"
      role="status"
      aria-label="The assistant is typing"
    >
      {[0, 150, 300].map((delay) => (
        <span
          key={delay}
          className="bg-muted-foreground/60 size-2 animate-bounce rounded-full"
          style={{ animationDelay: `${delay}ms` }}
        />
      ))}
    </div>
  );
}

function CopyButton({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);

  async function copy() {
    try {
      await navigator.clipboard.writeText(text.replace(/\s*\[\d+\]/g, ""));
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1500);
    } catch {
      // clipboard access was denied
    }
  }

  return (
    <button
      type="button"
      onClick={copy}
      aria-label={copied ? "Copied" : "Copy answer"}
      className="text-muted-foreground hover:bg-accent hover:text-foreground rounded-md p-1.5"
    >
      {copied ? (
        <CheckIcon className="size-4" />
      ) : (
        <CopyIcon className="size-4" />
      )}
    </button>
  );
}

function AssistantBody({ message }: { message: ChatMessage }) {
  const streaming = message.status === "STREAMING";
  const anchor = `msg-${message.key}`;
  const status: MessageStatus | "STREAMING" = message.status;

  if (streaming && message.content === "") return <TypingDots />;

  if (status === "NOT_FOUND") {
    return (
      <div className="rounded-lg border border-amber-200 bg-amber-50 p-4 text-amber-900">
        <p className="text-sm font-medium">Not found in your documents</p>
        <p className="mt-1 whitespace-pre-wrap">{message.content}</p>
      </div>
    );
  }

  if (status === "NO_DOCUMENTS") {
    return (
      <p className="text-muted-foreground">
        There are no searchable documents for this question. Upload a PDF, or
        choose a different selection, then ask again.{" "}
        <Link href="/dashboard/documents" className="underline">
          Go to Documents
        </Link>
      </p>
    );
  }

  return (
    <div className="grid gap-3">
      <p className="leading-relaxed whitespace-pre-wrap">
        <CitationText
          text={message.content}
          anchor={anchor}
          interactive={!streaming}
        />
        {streaming ? (
          <span className="bg-foreground/60 ml-0.5 inline-block h-4 w-0.5 translate-y-0.5 animate-pulse" />
        ) : null}
      </p>
      {status === "STOPPED" ? (
        <p className="text-muted-foreground text-xs">
          Stopped. This answer may be incomplete.
        </p>
      ) : null}
      {message.sources.length > 0 && !streaming ? (
        <SourceList sources={message.sources} anchor={anchor} />
      ) : null}
    </div>
  );
}

export function MessageBubble({ message }: { message: ChatMessage }) {
  if (message.role === "USER") {
    return (
      <div className="bg-primary text-primary-foreground ml-auto max-w-[85%] rounded-2xl rounded-br-md px-4 py-2.5 whitespace-pre-wrap">
        {message.content}
      </div>
    );
  }

  const canCopy =
    message.status !== "STREAMING" &&
    message.status !== "NO_DOCUMENTS" &&
    message.content !== "";

  return (
    <div className="flex gap-3">
      <div className="bg-primary text-primary-foreground mt-0.5 flex size-7 shrink-0 items-center justify-center rounded-lg text-xs font-semibold">
        D
      </div>
      <div className="min-w-0 flex-1">
        <AssistantBody message={message} />
        {canCopy || message.provider === "groq" ? (
          <div className="mt-2 flex items-center gap-2">
            {canCopy ? <CopyButton text={message.content} /> : null}
            {message.provider === "groq" ? (
              <span className="text-muted-foreground text-xs">
                Answered by the backup model
              </span>
            ) : null}
          </div>
        ) : null}
      </div>
    </div>
  );
}
