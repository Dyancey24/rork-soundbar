// Shake-for-feedback rules: one accepted note, every refusal the handler makes.
import { describe, expect, test } from "bun:test";
import {
  MAX_MESSAGE_LENGTH,
  RATE_WINDOW_MS,
  parseFeedback,
  withinRateLimit,
} from "./feedback-rules.ts";

const note = {
  id: "draft-1",
  message: "Love the shake gesture on the mix page.",
  replyEmail: "",
  page: "Menu",
  concept: "Bar",
  appVersion: "1.0",
  sentAt: "2026-12-28T19:30:00.000Z",
};

describe("parseFeedback", () => {
  test("accepts a plain note with no reply address", () => {
    const result = parseFeedback(note);
    expect(result.ok).toBe(true);
    if (result.ok) {
      expect(result.value.message).toContain("shake gesture");
      expect(result.value.replyEmail).toBe("");
      expect(result.value.page).toBe("Menu");
    }
  });

  test("accepts a note with a plausible reply address", () => {
    const result = parseFeedback({ ...note, replyEmail: "guest@example.com" });
    expect(result.ok).toBe(true);
    if (result.ok) expect(result.value.replyEmail).toBe("guest@example.com");
  });

  test("refuses an empty message", () => {
    const result = parseFeedback({ ...note, message: "   " });
    expect(result.ok).toBe(false);
    if (!result.ok) expect(result.error).toBe("message_empty");
  });

  test("refuses a message over the length cap", () => {
    const result = parseFeedback({ ...note, message: "x".repeat(MAX_MESSAGE_LENGTH + 1) });
    expect(result.ok).toBe(false);
    if (!result.ok) expect(result.error).toBe("message_too_long");
  });

  test("refuses a reply address that is not an email", () => {
    const result = parseFeedback({ ...note, replyEmail: "not-an-email" });
    expect(result.ok).toBe(false);
    if (!result.ok) expect(result.error).toBe("email_invalid");
  });

  test("refuses a body that is not an object", () => {
    expect(parseFeedback("hello").ok).toBe(false);
    expect(parseFeedback(null).ok).toBe(false);
  });
});

describe("withinRateLimit", () => {
  const now = 1_800_000_000_000;

  test("allows a sender under the hourly limit", () => {
    expect(withinRateLimit([now - 1000, now - 2000], now)).toBe(true);
  });

  test("refuses a sender at the limit inside the window", () => {
    const stamps = Array.from({ length: 10 }, (_, i) => now - i * 1000);
    expect(withinRateLimit(stamps, now)).toBe(false);
  });

  test("old sends stop counting once the window passes", () => {
    const stamps = Array.from({ length: 10 }, (_, i) => now - RATE_WINDOW_MS - i * 1000);
    expect(withinRateLimit(stamps, now)).toBe(true);
  });
});
