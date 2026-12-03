export function ChatSkeleton() {
  return (
    <div className="flex min-h-0 flex-1 flex-col" aria-busy="true">
      <div className="mx-auto flex w-full max-w-3xl flex-1 flex-col gap-6 px-4 py-6">
        <div className="bg-muted ml-auto h-10 w-2/5 animate-pulse rounded-2xl" />
        <div className="flex gap-3">
          <div className="bg-muted size-7 shrink-0 animate-pulse rounded-lg" />
          <div className="grid flex-1 gap-2">
            <div className="bg-muted h-4 w-full animate-pulse rounded" />
            <div className="bg-muted h-4 w-4/5 animate-pulse rounded" />
            <div className="bg-muted h-4 w-3/5 animate-pulse rounded" />
          </div>
        </div>
      </div>
    </div>
  );
}
