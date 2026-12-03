"use server";

import { revalidatePath } from "next/cache";
import { getAccessToken } from "@/lib/auth/session";
import { deleteConversation, renameConversation } from "./backend";
import type { ActionResult } from "./types";

export async function renameConversationAction(
  id: string,
  title: string,
): Promise<ActionResult> {
  const trimmed = title.trim();
  if (!trimmed) return { ok: false, error: "The title cannot be empty." };
  if (trimmed.length > 200)
    return { ok: false, error: "The title is too long." };

  const accessToken = await getAccessToken();
  if (!accessToken) return { ok: false, error: "Please sign in again." };

  const result = await renameConversation(accessToken, id, trimmed);
  if (!result.ok) {
    return {
      ok: false,
      error:
        result.problem.errors?.title ??
        result.problem.detail ??
        "Could not rename the chat.",
    };
  }
  revalidatePath("/dashboard/chat", "layout");
  return { ok: true };
}

export async function deleteConversationAction(
  id: string,
): Promise<ActionResult> {
  const accessToken = await getAccessToken();
  if (!accessToken) return { ok: false, error: "Please sign in again." };

  const result = await deleteConversation(accessToken, id);
  if (!result.ok) {
    return {
      ok: false,
      error: result.problem.detail ?? "Could not delete the chat.",
    };
  }
  revalidatePath("/dashboard/chat", "layout");
  return { ok: true };
}
