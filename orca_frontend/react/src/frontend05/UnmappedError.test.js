import { expect, it, vi } from "vitest";
import { resolveLoginError } from "../../../packages/react-login/src/internal/errors/loginError";

// Fault injection at the internal mapper: the current public adapter only
// emits REQUEST_UNAVAILABLE for generic errors.
it("uses local safe text without a host lookup for an unmapped client code", () => {
  const source = vi.fn(() => ({ title: "Host", paragraphs: ["Host copy"] }));
  const supportReference = { label: "Client failure reference", value: "client-9" };
  const view = resolveLoginError({
    kind: "generic-error",
    presentation: { code: "UNMAPPED_CLIENT_CODE", message: "Unmapped copy", supportReference },
  }, { source });

  expect.soft(source).not.toHaveBeenCalled();
  expect.soft(view.paragraphs).toEqual(["We could not complete the login request. Please try again."]);
  expect(view.code).toBe("UNMAPPED_CLIENT_CODE");
  expect(view.supportReference).toEqual(supportReference);
});
