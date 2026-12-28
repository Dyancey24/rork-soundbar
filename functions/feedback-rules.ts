// functions/feedback-rules.ts — what a shake-for-feedback note may carry.
//
// Pure decisions only: the shape of an accepted note and the sending limit.
// The handler in feedback.ts stores the note, then emails it; this module
// decides what is allowed in, so the rules can be tested on their own.

export const MAX_MESSAGE_LENGTH = 2000;
export const MAX_EMAIL_LENGTH = 254;
export const MAX_FIELD_LENGTH = 120;
/** Notes one address may send in an hour before the door politely closes. */
export const MAX_PER_HOUR = 10;
export const RATE_WINDOW_MS = 60 * 60 * 1000;

export type FeedbackInput = {
  /** Client-chosen id for this draft, so a retry reuses the same saved note. */
  id: string;
  message: string;
  /** Optional reply address; empty when the reader left it blank. */
  replyEmail: string;
  /** Human page name at the moment of the shake, e.g. "Menu". */
  page: string;
  /** "Bar" or "Kitchen". */
  concept: string;
  appVersion: string;
  sentAt: string;
};

export type FeedbackRejection = { ok: false; error: string };
export type FeedbackParse = { ok: true; value: FeedbackInput } | FeedbackRejection;

function asString(value: unknown): string {
  return typeof value === "string" ? value.trim() : "";
}

function cleanField(value: unknown, fallback: string): string {
  const text = asString(value).replace(/\s+/g, " ");
  return (text.length > 0 ? text : fallback).slice(0, MAX_FIELD_LENGTH);
}

/** True when an optional reply address is present and plausibly deliverable. */
export function isPlausibleEmail(email: string): boolean {
  if (email.length === 0 || email.length > MAX_EMAIL_LENGTH) return false;
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

/**
 * Validates one incoming note. Accepts: a non-blank message within the
 * length cap, with an optional plausible reply address. Refuses everything
 * else with the error the caller should surface.
 */
export function parseFeedback(raw: unknown): FeedbackParse {
  if (typeof raw !== "object" || raw === null) {
    return { ok: false, error: "invalid_body" };
  }
  const body = raw as Record<string, unknown>;

  const message = asString(body.message);
  if (message.length === 0) return { ok: false, error: "message_empty" };
  if (message.length > MAX_MESSAGE_LENGTH) return { ok: false, error: "message_too_long" };

  const replyEmail = asString(body.replyEmail);
  if (replyEmail.length > 0 && !isPlausibleEmail(replyEmail)) {
    return { ok: false, error: "email_invalid" };
  }

  const id = asString(body.id).slice(0, 64);
  return {
    ok: true,
    value: {
      id: id.length > 0 ? id : crypto.randomUUID(),
      message,
      replyEmail,
      page: cleanField(body.page, "Soundbar"),
      concept: cleanField(body.concept, "Bar"),
      appVersion: cleanField(body.appVersion, "unknown"),
      sentAt: cleanField(body.sentAt, new Date().toISOString()),
    },
  };
}

/** True when this sender still has room under the hourly sending limit. */
export function withinRateLimit(sentTimestamps: number[], now: number): boolean {
  const recent = sentTimestamps.filter((ts) => now - ts < RATE_WINDOW_MS && ts <= now);
  return recent.length < MAX_PER_HOUR;
}
