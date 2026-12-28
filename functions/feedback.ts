// functions/feedback.ts — shake-for-feedback notes, saved then emailed.
//
// One global Durable Object ("global:feedback") keeps every note with an
// `emailed` flag. POST /feedback validates the note (feedback-rules.ts),
// saves it FIRST, then emails it through the toolkit to
// hello@mentallydelicio.us. The toolkit only delivers to a Rork account
// with access to this project, so when hello@ is not one yet the note goes
// to the project owner instead of being lost — `deliveredTo` says which.
// A failed email leaves the row saved with emailed=0; the same draft id
// retries the send instead of storing a duplicate.

import { DurableObject } from "cloudflare:workers";
import {
  RATE_WINDOW_MS,
  parseFeedback,
  withinRateLimit,
  type FeedbackInput,
} from "./feedback-rules";

type FeedbackEnv = {
  DO: Fetcher;
  EXPO_PUBLIC_RORK_TOOLKIT_SECRET_KEY?: string;
  EXPO_PUBLIC_TOOLKIT_URL?: string;
};

/** Where feedback should land; the toolkit falls back when it must. */
const FEEDBACK_TO = "hello@mentallydelicio.us";
const TOOLKIT_DEFAULT_URL = "https://toolkit.rork.com";

type StoredNote = FeedbackInput & { emailed: number; deliveredTo: string };

export class FeedbackStore extends DurableObject {
  constructor(ctx: DurableObjectState, env: unknown) {
    super(ctx, env);
    this.ctx.storage.sql.exec(`
      CREATE TABLE IF NOT EXISTS notes (
        id TEXT PRIMARY KEY,
        message TEXT NOT NULL,
        reply_email TEXT NOT NULL,
        page TEXT NOT NULL,
        concept TEXT NOT NULL,
        app_version TEXT NOT NULL,
        sent_at TEXT NOT NULL,
        emailed INTEGER NOT NULL DEFAULT 0,
        delivered_to TEXT NOT NULL DEFAULT '',
        created_at INTEGER NOT NULL
      );
      CREATE TABLE IF NOT EXISTS attempts (
        ip_hash TEXT NOT NULL,
        ts INTEGER NOT NULL
      );
    `);
  }

  override async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);

    if (request.method === "POST" && url.pathname === "/feedback/store") {
      const body = (await request.json().catch(() => null)) as
        | (FeedbackInput & { ipHash?: string })
        | null;
      if (!body || typeof body.id !== "string") {
        return Response.json({ error: "invalid_body" }, { status: 400 });
      }
      const existing = this.ctx.storage.sql
        .exec("SELECT * FROM notes WHERE id = ?", body.id)
        .toArray()[0] as StoredNote | undefined;
      if (existing) {
        return Response.json({ saved: true, emailed: existing.emailed === 1 });
      }
      const now = Date.now();
      const ipHash = typeof body.ipHash === "string" ? body.ipHash : "unknown";
      const stamps = this.ctx.storage.sql
        .exec("SELECT ts FROM attempts WHERE ip_hash = ? AND ts > ?", ipHash, now - RATE_WINDOW_MS)
        .toArray()
        .map((row) => Number((row as { ts: number }).ts));
      if (!withinRateLimit(stamps, now)) {
        return Response.json({ error: "rate_limited" }, { status: 429 });
      }
      this.ctx.storage.sql.exec(
        `INSERT INTO notes (id, message, reply_email, page, concept, app_version, sent_at, emailed, delivered_to, created_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, 0, '', ?)`,
        body.id, body.message, body.replyEmail, body.page, body.concept,
        body.appVersion, body.sentAt, now
      );
      this.ctx.storage.sql.exec("INSERT INTO attempts (ip_hash, ts) VALUES (?, ?)", ipHash, now);
      return Response.json({ saved: true, emailed: false });
    }

    if (request.method === "POST" && url.pathname === "/feedback/mark") {
      const body = (await request.json().catch(() => null)) as
        | { id?: string; deliveredTo?: string }
        | null;
      if (!body?.id) return Response.json({ error: "invalid_body" }, { status: 400 });
      this.ctx.storage.sql.exec(
        "UPDATE notes SET emailed = 1, delivered_to = ? WHERE id = ?",
        body.deliveredTo ?? "", body.id
      );
      return Response.json({ ok: true });
    }

    return new Response("not found", { status: 404 });
  }
}

/** SHA-256 makes an IP safe to keep: the rate limit needs it, nothing else does. */
async function hashIp(request: Request): Promise<string> {
  const ip = request.headers.get("CF-Connecting-IP") ?? "unknown";
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(ip));
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

/** Builds the DO-routing request the store expects. */
function storeRequest(path: string, body: unknown): Request {
  const wrapped = new Request(`https://do${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  wrapped.headers.set("X-Rork-DO-Class", "FeedbackStore");
  wrapped.headers.set("X-Rork-DO-Id", "global:feedback");
  return wrapped;
}

type EmailOutcome = { ok: boolean; deliveredTo: string };

/**
 * Emails one saved note. Tries hello@ first; the toolkit refuses addresses
 * that are not Rork accounts on this project, and then the note goes to
 * the project owner (no `to`) so feedback is never silently dropped.
 */
async function emailNote(env: FeedbackEnv, note: FeedbackInput): Promise<EmailOutcome> {
  const key = env.EXPO_PUBLIC_RORK_TOOLKIT_SECRET_KEY;
  if (!key) return { ok: false, deliveredTo: "" };
  const base = env.EXPO_PUBLIC_TOOLKIT_URL ?? TOOLKIT_DEFAULT_URL;
  const fields = [
    { label: "Message", value: note.message },
    { label: "Reply email", value: note.replyEmail.length > 0 ? note.replyEmail : "Not given" },
    { label: "Page", value: note.page },
    { label: "House", value: note.concept },
    { label: "App version", value: note.appVersion },
    { label: "Sent at", value: note.sentAt },
  ];
  const send = async (to?: string): Promise<Response> =>
    fetch(`${base}/v2/email/form-submission`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${key}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        form: "Soundbar feedback",
        ...(to ? { to } : {}),
        fields,
      }),
    });

  try {
    const direct = await send(FEEDBACK_TO);
    if (direct.ok) return { ok: true, deliveredTo: FEEDBACK_TO };
    const detail = await direct.text().catch(() => "");
    if (!detail.includes("recipient_not_on_project") && direct.status !== 403) {
      return { ok: false, deliveredTo: "" };
    }
    const owner = await send();
    if (owner.ok) return { ok: true, deliveredTo: "owner" };
    return { ok: false, deliveredTo: "" };
  } catch {
    return { ok: false, deliveredTo: "" };
  }
}

/** POST /feedback — save the note, email it, and say plainly what happened. */
export async function handleFeedback(request: Request, env: FeedbackEnv): Promise<Response> {
  if (request.method !== "POST") {
    return Response.json({ error: "method_not_allowed" }, { status: 405 });
  }
  const raw = await request.json().catch(() => null);
  const parsed = parseFeedback(raw);
  if (!parsed.ok) {
    return Response.json({ error: parsed.error }, { status: 400 });
  }
  const note = parsed.value;

  const stored = await env.DO.fetch(
    storeRequest("/feedback/store", { ...note, ipHash: await hashIp(request) })
  );
  if (stored.status === 429) {
    return Response.json({ error: "rate_limited" }, { status: 429 });
  }
  if (!stored.ok) {
    return Response.json({ error: "couldnt_save" }, { status: 502 });
  }
  const saved = (await stored.json().catch(() => null)) as { emailed?: boolean } | null;
  if (saved?.emailed) {
    return Response.json({ ok: true, duplicate: true });
  }

  const outcome = await emailNote(env, note);
  if (!outcome.ok) {
    // Saved with emailed=0: the reader keeps the draft and a retry with the
    // same id resumes here instead of storing a second copy.
    return Response.json({ ok: false, saved: true, error: "couldnt_send" }, { status: 502 });
  }
  await env.DO.fetch(storeRequest("/feedback/mark", { id: note.id, deliveredTo: outcome.deliveredTo }));
  return Response.json({ ok: true, deliveredTo: outcome.deliveredTo });
}
