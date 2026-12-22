import type { ReactElement } from "react";
import type { LoginResult } from "../api/login";
import { CLIENT_ERROR_CATALOG, type SupportReference } from "./clientErrorCatalog";

export type OrcaLoginErrorKey =
  | "login.rejected"
  | "login.apiError"
  | "login.requestUnavailable";

export type OrcaLoginErrorContent = Readonly<{
  title: string;
  paragraphs: readonly [string, ...string[]];
}>;

export type OrcaLoginErrorView = OrcaLoginErrorContent & Readonly<{
  code: string;
  messageKey: OrcaLoginErrorKey;
  supportReference?: Readonly<SupportReference>;
}>;

export type OrcaLoginErrorOptions = {
  overrides?: Partial<Record<OrcaLoginErrorKey, OrcaLoginErrorContent>>;
  source?: (key: OrcaLoginErrorKey) => OrcaLoginErrorContent | null | undefined;
  render?: (view: OrcaLoginErrorView) => ReactElement | null;
  target?: HTMLElement | null;
};

type Failure = Extract<LoginResult, { presentation: unknown }>;

function own(value: unknown, key: string): unknown {
  try {
    if (value && typeof value === "object" && !Array.isArray(value) && Object.hasOwn(value, key)) {
      return Reflect.get(value, key);
    }
  } catch {
    // An untyped host may supply a throwing getter or proxy.
  }
  return undefined;
}

export function errorOption<K extends "render" | "source" | "target">(
  options: OrcaLoginErrorOptions | undefined,
  key: K,
): OrcaLoginErrorOptions[K] {
  const value = own(options, key);
  if (key === "target") {
    try {
      // A forged prototype passes instanceof but fails the native DOM brand check.
      if (!(value instanceof HTMLElement) ||
          Node.prototype.getRootNode.call(value, { composed: true }) !== document) {
        return undefined;
      }
      return value as OrcaLoginErrorOptions[K];
    } catch {
      return undefined;
    }
  }
  return (typeof value === "function" ? value : undefined) as OrcaLoginErrorOptions[K];
}

function nonblank(value: unknown): value is string {
  return typeof value === "string" && value.trim().length > 0;
}

function content(value: unknown): OrcaLoginErrorContent | undefined {
  try {
    if (value instanceof Promise) {
      // Unsupported async sources cannot update the current attempt.
      void value.catch(() => undefined);
      return;
    }
    const title = own(value, "title");
    const lines = own(value, "paragraphs");
    if (!nonblank(title) || !Array.isArray(lines) || !lines.length) return;
    const paragraphs: string[] = [];
    for (let i = 0; i < lines.length; i++) {
      if (!Object.hasOwn(lines, i)) return;
      const line: unknown = lines[i];
      if (!nonblank(line)) return;
      paragraphs.push(line);
    }
    return { title, paragraphs: paragraphs as [string, ...string[]] };
  } catch {
    return;
  }
}

function resolveContent(options: OrcaLoginErrorOptions | undefined, key: OrcaLoginErrorKey) {
  const override = content(own(own(options, "overrides"), key));
  if (override) return override;
  try {
    return content(errorOption(options, "source")?.(key));
  } catch {
    return undefined;
  }
}

export function resolveLoginError(
  result: Failure,
  options?: OrcaLoginErrorOptions,
): OrcaLoginErrorView {
  const { code, message, supportReference } = result.presentation;
  const key = result.kind === "generic-error"
    ? "login.requestUnavailable"
    : result.rejected ? "login.rejected" : "login.apiError";
  const fallback = CLIENT_ERROR_CATALOG.REQUEST_UNAVAILABLE.message;
  // Unknown stable API codes share login.apiError. Only mapped client
  // failures may consult host content or use their supplied text.
  const mapped = result.kind === "stable-error" || code === "REQUEST_UNAVAILABLE";
  const resolved = mapped ? resolveContent(options, key) : undefined;
  const paragraphs: OrcaLoginErrorContent["paragraphs"] =
    resolved?.paragraphs ?? [mapped && nonblank(message) ? message : fallback];

  return Object.freeze({
    code,
    messageKey: key,
    title: resolved?.title ?? "Login request was not completed",
    paragraphs: Object.freeze(paragraphs),
    ...(supportReference && nonblank(supportReference.value)
      ? { supportReference: Object.freeze({
          label: supportReference.label,
          value: supportReference.value,
        }) }
      : {}),
  });
}
