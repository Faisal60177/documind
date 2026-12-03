import Link from "next/link";

const SUGGESTIONS = [
  "Summarize the key points of my documents",
  "What are the main topics covered?",
  "List the important definitions",
];

export function EmptyState({
  hasDocuments,
  onPick,
}: {
  hasDocuments: boolean;
  onPick: (text: string) => void;
}) {
  return (
    <div className="mx-auto flex w-full max-w-xl flex-1 flex-col items-center justify-center gap-6 px-4 py-10 text-center">
      <div className="bg-primary text-primary-foreground flex size-12 items-center justify-center rounded-2xl text-xl font-semibold">
        D
      </div>
      <div>
        <h1 className="text-2xl font-semibold">Ask your documents</h1>
        <p className="text-muted-foreground mt-1">
          Ask in English, Bangla or another language. Every answer cites its
          sources.
        </p>
      </div>
      {hasDocuments ? (
        <div className="flex flex-wrap justify-center gap-2">
          {SUGGESTIONS.map((suggestion) => (
            <button
              key={suggestion}
              type="button"
              onClick={() => onPick(suggestion)}
              className="hover:bg-accent rounded-full border px-4 py-2 text-sm"
            >
              {suggestion}
            </button>
          ))}
        </div>
      ) : (
        <p className="text-muted-foreground text-sm">
          You have no searchable documents yet.{" "}
          <Link href="/dashboard/documents" className="underline">
            Upload a PDF
          </Link>{" "}
          and wait until it shows Ready.
        </p>
      )}
    </div>
  );
}
