import { Component, type ReactNode } from "react";
import { act, cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  OrcaLogin,
  type OrcaLoginErrorContent,
  type OrcaLoginErrorKey,
  type OrcaLoginErrorOptions,
  type OrcaLoginErrorView,
  type OrcaLoginProps,
} from "@oneofwolvesbilly/orca-react-login";

const copy: OrcaLoginErrorContent = {
  title: "Sign-in help",
  paragraphs: ["Check your details.", "Try again."],
};
const rejection = () => Response.json({
  status: 401, code: "LOGIN_REJECTED", message: "Login was rejected",
  loginFailureReferenceId: "audit-7",
}, { status: 401 });
const request = vi.fn<typeof fetch>();
let target: HTMLDivElement;

beforeEach(() => {
  target = document.createElement("div");
  document.body.append(target);
  request.mockReset().mockResolvedValueOnce(rejection());
  vi.stubGlobal("fetch", request);
});

afterEach(() => {
  cleanup();
  target.remove();
  vi.unstubAllGlobals();
});

function login(errorPresentation?: OrcaLoginErrorOptions) {
  return <OrcaLogin branding={{ productName: "Host", supportingCopy: "Welcome" }}
    errorPresentation={errorPresentation} />;
}

function submit() {
  fireEvent.change(screen.getByLabelText("Login identifier"), { target: { value: "private-user" } });
  fireEvent.change(screen.getByLabelText("Password"), { target: { value: "private-password" } });
  fireEvent.click(screen.getByRole("button", { name: "Sign in" }));
}

function custom(view: OrcaLoginErrorView) {
  return <aside data-testid="custom" className="result error">
    <h2>{view.title}</h2>
    {view.paragraphs.map((text: string, index: number) => <p key={index}>{text}</p>)}
    <span>{view.code}</span>
    {view.supportReference && <span className="reference">
      {view.supportReference.label} {view.supportReference.value}
    </span>}
  </aside>;
}

describe("frontend-05 public login error presentation", () => {
  it("keeps the default rejection and reference when options are absent", async () => {
    render(login());
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("Login was rejected");
    expect(alert).toHaveTextContent("Login failure reference");
    expect(alert).toHaveTextContent("audit-7");
    expect(request).toHaveBeenCalledTimes(1);
  });

  it("uses the complete override before consulting the source", async () => {
    const source = vi.fn(() => ({ ...copy, title: "Lower priority" }));
    render(login({ overrides: { "login.rejected": copy }, source }));
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("Sign-in help");
    expect(alert.textContent).toMatch(/Check your details\.[\s\S]*Try again\./);
    expect(alert).not.toHaveTextContent("Login was rejected");
    expect(alert).toHaveTextContent("audit-7");
    expect(source).not.toHaveBeenCalled();
  });

  it.each([null, "bad", [], { title: "Partial", paragraphs: ["ok", "  "] },
    { title: "Partial", paragraphs: Array(1) },
    { get title() { throw new Error("private detail"); } },
  ])("skips invalid override %# and renders source data literally", async (invalid) => {
    const source = vi.fn(() => ({ title: "Source", paragraphs: ["<img src=x>"] }));
    const options: unknown = { overrides: { "login.rejected": invalid }, source };
    render(login(options as OrcaLoginErrorOptions));
    submit();
    const alert = await screen.findByRole("alert");
    expect(source.mock.calls).toEqual([["login.rejected"]]);
    expect(alert).toHaveTextContent("<img src=x>");
    expect(alert.querySelector("img")).toBeNull();
    expect(alert).not.toHaveTextContent("Partial");
    expect(request).toHaveBeenCalledTimes(1);
  });

  it.each([
    [401, "LOGIN_REJECTED", "Different wording", "login.rejected"],
    [400, "VALIDATION_ERROR", "Login was rejected", "login.apiError"],
    [500, "FUTURE_CODE", "Different wording", "login.apiError"],
  ] as const)("selects a key for %s %s without parsing text", async (status, code, message, key) => {
    request.mockReset().mockResolvedValueOnce(Response.json({
      status, code, message, loginFailureReferenceId: "audit-7", internal: "private-detail",
    }, { status }));
    const source = vi.fn((_: OrcaLoginErrorKey) => copy);
    const renderer = vi.fn(custom);
    const options: OrcaLoginProps["errorPresentation"] = { source, render: renderer };
    const host = render(login(options));
    submit();
    const alert = await screen.findByRole("alert");
    host.rerender(login(options));
    expect(source.mock.calls).toEqual([[key]]);
    const view = renderer.mock.calls[0][0];
    expect(view).toEqual({
      code, messageKey: key, ...copy,
      ...(status === 401 ? { supportReference: { label: "Login failure reference", value: "audit-7" } } : {}),
    });
    expect(Object.isFrozen(view)).toBe(true);
    expect(Object.isFrozen(view.paragraphs)).toBe(true);
    expect(alert).toHaveTextContent(code);
    expect(alert.textContent).not.toMatch(/private-|login\.rejected|login\.apiError/);
    expect(request).toHaveBeenCalledTimes(1);
  });

  it.each([true, false])("moves only one alert outside the card, custom=%s", async (replace) => {
    render(login({ target, render: replace ? custom : undefined }));
    submit();
    const alert = await screen.findByRole("alert");
    expect(target).toContainElement(alert);
    expect(screen.getAllByRole("alert")).toHaveLength(1);
    expect(alert).toHaveTextContent("audit-7");
    expect(Boolean(within(alert).queryByTestId("custom"))).toBe(replace);
    expect(target).not.toContainElement(screen.getByRole("link", { name: "Powered by Orca" }));
    expect(screen.getByText("© 2026 Chen Chih-hao")).toBeVisible();
    target.remove();
    await waitFor(() => expect(screen.getByRole("alert")).toHaveTextContent("audit-7"));
    expect(request).toHaveBeenCalledTimes(1);
  });

  it("removes custom output on retry and never restores it on success", async () => {
    request.mockResolvedValueOnce(new Response(null, { status: 204 }));
    render(login({ render: custom, target }));
    submit();
    await screen.findByRole("alert");
    expect(within(target).getByTestId("custom")).toBeVisible();
    submit();
    expect(screen.queryByRole("alert")).toBeNull();
    await screen.findByRole("status");
    expect(target).toBeEmptyDOMElement();
    expect(request).toHaveBeenCalledTimes(2);
  });

  it.each([
    () => { throw new Error("private-source"); },
    () => Promise.resolve({ ...copy, title: "Late" }),
    () => ({ title: "Invalid", paragraphs: [] }),
    () => null,
  ])("falls back to safe text inside the custom renderer for bad source %#", async (source) => {
    render(login({ source, render: custom } as unknown as OrcaLoginErrorOptions));
    submit();
    const alert = await screen.findByRole("alert");
    expect(within(alert).getByTestId("custom")).toHaveTextContent("Login was rejected");
    expect(alert).not.toHaveTextContent(/private-source|Late|Invalid/);
    expect(request).toHaveBeenCalledTimes(1);
  });

  function Broken(): never { throw new Error("private-render"); }

  it.each([null, 42, () => null, () => ({}), () => { throw new Error("private-render"); },
    () => <Broken />,
  ])("preserves resolved copy and reference on renderer failure %#", async (bad) => {
    const options: unknown = { render: bad, source: () => copy, code: "FORGED" };
    render(login(options as OrcaLoginErrorOptions));
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("Sign-in help");
    expect(alert).toHaveTextContent("LOGIN_REJECTED");
    expect(alert).toHaveTextContent("audit-7");
    expect(alert).not.toHaveTextContent(/private-render|FORGED/);
    expect(request).toHaveBeenCalledTimes(1);
  });

  it.each([201, 500])("keeps diagnostic ownership on transport failure with diagnostic %i", async status => {
    request.mockReset().mockRejectedValueOnce(new Error("private-transport"))
      .mockResolvedValueOnce(Response.json({ clientFailureReferenceId: "client-9" }, { status }));
    const source = vi.fn(() => copy);
    render(login({ source, render: custom }));
    submit();
    const alert = await screen.findByRole("alert");
    expect(request).toHaveBeenCalledTimes(2);
    expect(request.mock.calls[1][0]).toBe("/api/client-diagnostics");
    expect(JSON.parse(String(request.mock.calls[1][1]?.body))).toEqual({
      operation: "PASSWORD_LOGIN", clientApplication: "REACT", category: "TRANSPORT_FAILURE",
    });
    expect(alert).toHaveTextContent("REQUEST_UNAVAILABLE");
    expect(alert).not.toHaveTextContent(/private-|Login failure reference|TRANSPORT_FAILURE/);
    if (status === 201) {
      expect(alert).toHaveTextContent("Client failure reference");
      expect(alert).toHaveTextContent("client-9");
    } else {
      expect(alert).not.toHaveTextContent(/client-9|Client failure reference/);
    }
    expect(source.mock.calls).toEqual([["login.requestUnavailable"]]);
  });

  it("does not retry a throwing callback when React recovers or the target changes", async () => {
    const renderError = vi.fn(() => { throw new Error("private-render"); });
    const host = render(login({ render: renderError, target }));
    submit();
    await screen.findByRole("alert");
    host.rerender(login({ render: renderError }));
    expect(target).toBeEmptyDOMElement();
    expect(screen.getByRole("alert")).toHaveTextContent("audit-7");
    expect(renderError).toHaveBeenCalledTimes(1);
    expect(request).toHaveBeenCalledTimes(1);
  });

  it("keeps a second instance inline without replacing the first host's alert", async () => {
    request.mockResolvedValueOnce(rejection());
    render(login({ target }));
    submit();
    await screen.findByRole("alert");
    const first = within(target).getByRole("alert");
    const second = render(login({ target, render: custom }));
    fireEvent.submit(second.container.querySelector("form")!);
    await within(second.container).findByTestId("custom");
    expect(within(target).getByRole("alert")).toBe(first);
    expect(screen.getAllByRole("alert")).toHaveLength(2);
  });

  it("ignores a late failure after a newer successful attempt", async () => {
    let finish!: (value: Response) => void;
    const pending = new Promise<Response>(resolve => { finish = resolve; });
    request.mockReset().mockReturnValueOnce(pending)
      .mockResolvedValueOnce(new Response(null, { status: 204 }));
    const source = vi.fn(() => copy);
    const host = render(login({ source, target }));
    submit();
    fireEvent.submit(host.container.querySelector("form")!);
    await screen.findByRole("status");
    await act(async () => { finish(rejection()); });
    expect(source).not.toHaveBeenCalled();
    expect(screen.queryByRole("alert")).toBeNull();
    expect(screen.getByRole("status")).toBeVisible();
  });
});

const loginUrl = "/api/auth/login";
const diagnosticUrl = "/api/client-diagnostics";
const unavailable = "We could not complete the login request. Please try again.";

function expectRequests(...urls: string[]) {
  expect(request.mock.calls.map(([url]) => url)).toEqual(urls);
}

describe("A1–A3 content and lookup boundaries", () => {
  it("preserves an unfamiliar stable code and safe message without settings", async () => {
    request.mockReset().mockResolvedValueOnce(Response.json({
      status: 500, code: "NEW_CODE", message: "Service temporarily unavailable",
    }, { status: 500 }));
    render(login());
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("NEW_CODE");
    expect(alert).toHaveTextContent("Service temporarily unavailable");
    expect(alert).not.toHaveTextContent(/reference|login\.apiError/i);
    expectRequests(loginUrl);
  });

  it("keeps the key independent of brand, layout and backend wording", async () => {
    const source = vi.fn(() => copy);
    request.mockResolvedValueOnce(Response.json({
      status: 401, code: "LOGIN_REJECTED", message: "Sign-in declined",
      loginFailureReferenceId: "audit-8",
    }, { status: 401 }));
    const host = render(login({ source }));
    submit();
    await screen.findByRole("alert");
    host.unmount();
    render(<OrcaLogin branding={{ productName: "Other", supportingCopy: "Hello" }}
      errorPresentation={{ source, target, render: custom }} />);
    submit();
    expect(await within(target).findByRole("alert")).toHaveTextContent("audit-8");
    expect(source.mock.calls).toEqual([["login.rejected"], ["login.rejected"]]);
    expectRequests(loginUrl, loginUrl);
  });

  it("uses local text for unusable default copy without losing code or reference", async () => {
    request.mockReset().mockResolvedValueOnce(Response.json({
      status: 401, code: "LOGIN_REJECTED", message: "  ", loginFailureReferenceId: "audit-7",
    }, { status: 401 }));
    render(login());
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent(unavailable);
    expect(alert).toHaveTextContent("LOGIN_REJECTED");
    expect(alert).toHaveTextContent("audit-7");
    expectRequests(loginUrl);
  });

  it.each([
    { overrides: { LOGIN_REJECTED: copy, "login.unknown": copy } },
    { overrides: Object.create({ "login.rejected": copy }) },
    { overrides: Object.assign([], { "login.rejected": copy }) },
    { overrides: { "login.rejected": Object.create(copy) } },
    { overrides: { "login.rejected": { title: " ", paragraphs: ["Bad"] } } },
    { overrides: { "login.rejected": { title: "Bad", paragraphs: [17] } } },
    { get overrides() { throw new Error("private"); } },
  ])("skips unknown, inherited or malformed overrides %#", async options => {
    const source = vi.fn(() => ({ title: "Safe source", paragraphs: ["Try later"] }));
    const settings = Object.create(Object.getPrototypeOf(options), Object.getOwnPropertyDescriptors(options));
    settings.source = source;
    render(login(settings));
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("Safe source");
    expect(alert).not.toHaveTextContent(/Sign-in help|Bad|private/);
    expect(source.mock.calls).toEqual([["login.rejected"]]);
    expectRequests(loginUrl);
  });

  it.each([null, " ", 1, [], { source: 42 }, Object.create({ source: () => copy })])(
    "defaults without trusting untyped options %#", async options => {
      render(login(options as OrcaLoginErrorOptions));
      submit();
      expect(await screen.findByRole("alert")).toHaveTextContent("Login was rejected");
      expectRequests(loginUrl);
    },
  );

  it("ignores attempts to change reserved fields, endpoints and footer through branding or content", async () => {
    const forged = {
      code: "FORGED", supportReference: { label: "FORGED", value: "FORGED" },
      endpoint: "/forged", attribution: "FORGED", copyright: "FORGED",
    };
    const branding = { productName: "Host", supportingCopy: "Hi", ...forged,
      errorPresentation: { source: () => ({ ...copy, title: "FORGED" }) } };
    const options = { ...forged, source: () => ({ ...copy, ...forged }) };
    render(<OrcaLogin branding={branding} errorPresentation={options} />);
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent(copy.title);
    expect(alert).toHaveTextContent("LOGIN_REJECTED");
    expect(alert).toHaveTextContent("Login failure reference");
    expect(alert).toHaveTextContent("audit-7");
    expect(document.body).not.toHaveTextContent("FORGED");
    const link = screen.getByRole("link", { name: "Powered by Orca" });
    expect(link).toHaveAttribute("href", "https://github.com/OneOfWolvesBilly/Orca");
    expect(link).toHaveAttribute("target", "_blank");
    expect(link.getAttribute("rel")?.split(" ")).toEqual(expect.arrayContaining(["noopener", "noreferrer"]));
    expect(screen.getByText("© 2026 Chen Chih-hao")).toBeVisible();
    expectRequests(loginUrl);
  });

  it("ignores a pending source after a replacement error arrives", async () => {
    let finish!: (data: OrcaLoginErrorContent) => void;
    const pending = new Promise<OrcaLoginErrorContent>(resolve => { finish = resolve; });
    const source = vi.fn().mockReturnValueOnce(pending).mockReturnValueOnce(copy);
    request.mockResolvedValueOnce(rejection());
    render(login({ source }));
    submit();
    expect(await screen.findByRole("alert")).toHaveTextContent("Login was rejected");
    submit();
    await screen.findByText(copy.title);
    await act(async () => { finish({ ...copy, title: "Too late" }); });
    expect(screen.getByRole("alert")).toHaveTextContent(copy.title);
    expect(document.body).not.toHaveTextContent("Too late");
    expect(source).toHaveBeenCalledTimes(2);
    expectRequests(loginUrl, loginUrl);
  });
});

// A host boundary makes an escaped render failure an explicit assertion.
class HostBoundary extends Component<{ children: ReactNode }> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  render() {
    return this.state.failed ? <div role="alert">Host caught a crash</div> : this.props.children;
  }
}

describe("A6 destination and recovery", () => {
  it.each([
    null, "body", {}, document.createElement("div"),
    document.implementation.createHTMLDocument().body,
    Object.create(HTMLElement.prototype),
  ])("uses inline placement for invalid destination %#", async candidate => {
    const host = render(<HostBoundary>{login({ target: candidate as HTMLElement })}</HostBoundary>);
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).not.toHaveTextContent("Host caught a crash");
    expect(host.container).toContainElement(alert);
    expect(alert).toHaveTextContent("audit-7");
    expectRequests(loginUrl);
  });

  it("clears the portal and releases ownership on unmount without new requests", async () => {
    const host = render(login({ target }));
    submit();
    await within(target).findByRole("alert");
    host.unmount();
    expect(target).toBeEmptyDOMElement();
    request.mockResolvedValueOnce(rejection());
    render(login({ target }));
    expectRequests(loginUrl);
    submit();
    await within(target).findByRole("alert");
    expectRequests(loginUrl, loginUrl);
  });

  it("skips presentation when a pending attempt finishes after unmount", async () => {
    let finish!: (response: Response) => void;
    const pending = new Promise<Response>(resolve => { finish = resolve; });
    request.mockReset().mockReturnValueOnce(pending);
    const source = vi.fn(() => copy);
    const renderer = vi.fn(custom);
    const host = render(login({ source, render: renderer, target }));
    submit();
    host.unmount();
    await act(async () => { finish(rejection()); });
    expect(source).not.toHaveBeenCalled();
    expect(renderer).not.toHaveBeenCalled();
    expect(target).toBeEmptyDOMElement();
    expectRequests(loginUrl);
  });

  it("resets a failed renderer only for a new attempt", async () => {
    const renderer = vi.fn(custom).mockImplementationOnce(() => { throw new Error("private"); });
    request.mockResolvedValueOnce(rejection());
    const host = render(login({ render: renderer, target }));
    submit();
    const alert = await within(target).findByRole("alert");
    expect(alert).toHaveTextContent("audit-7");
    expect(screen.queryByTestId("custom")).toBeNull();
    host.rerender(login({ render: renderer }));
    expect(renderer).toHaveBeenCalledTimes(1);
    submit();
    expect(await screen.findByTestId("custom")).toHaveTextContent("audit-7");
    expect(renderer).toHaveBeenCalledTimes(2);
    expectRequests(loginUrl, loginUrl);
  });
});

describe("A7 reference eligibility and side effects", () => {
  it("does not log raw host callback errors or retry after fallback", async () => {
    const logs = (["error", "warn", "log", "info", "debug"] as const)
      .map(level => vi.spyOn(console, level));
    try {
      const fail = vi.fn(() => { throw new Error("private-callback"); });
      render(login({ source: fail, render: fail }));
      submit();
      expect(await screen.findByRole("alert")).toHaveTextContent("audit-7");
      expect(fail).toHaveBeenCalledTimes(2);
      expect(fail.mock.calls[0]).toEqual(["login.rejected"]);
      expect(fail.mock.calls[1]).toEqual([expect.objectContaining({ code: "LOGIN_REJECTED" })]);
      for (const log of logs) {
        expect(log.mock.calls.flat().map(String).join(" ")).not.toContain("private-callback");
      }
      expectRequests(loginUrl);
    } finally {
      logs.forEach(log => log.mockRestore());
    }
  });

  it.each([undefined, null, "", "  "])("omits unusable audit reference %#", async reference => {
    request.mockReset().mockResolvedValueOnce(Response.json({
      status: 401, code: "LOGIN_REJECTED", message: "Rejected",
      loginFailureReferenceId: reference, clientFailureReferenceId: "forged",
    }, { status: 401 }));
    const renderer = vi.fn(custom);
    render(login({ render: renderer }));
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).not.toHaveTextContent(/reference|forged/i);
    expect(renderer.mock.calls[0][0]).not.toHaveProperty("supportReference");
    expectRequests(loginUrl);
  });

  it.each([undefined, null, "", "  ", 17, {}])("omits invalid diagnostic reference %#", async reference => {
    request.mockReset().mockRejectedValueOnce(new Error("private")).mockResolvedValueOnce(
      Response.json({ clientFailureReferenceId: reference, loginFailureReferenceId: "forged" }, { status: 201 }));
    const renderer = vi.fn(custom);
    render(login({ render: renderer }));
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("REQUEST_UNAVAILABLE");
    expect(alert).not.toHaveTextContent(/reference|forged|private/i);
    expect(renderer.mock.calls[0][0]).not.toHaveProperty("supportReference");
    expectRequests(loginUrl, diagnosticUrl);
  });

  it.each(["login", "client"])("protects the nested %s reference from mutation", async origin => {
    if (origin === "client") {
      request.mockReset().mockRejectedValueOnce(new Error("private"))
        .mockResolvedValueOnce(Response.json({ clientFailureReferenceId: "client-9" }, { status: 201 }));
    }
    const renderer = vi.fn(custom);
    render(login({ render: renderer }));
    submit();
    const alert = await screen.findByRole("alert");
    const ref = renderer.mock.calls[0][0].supportReference!;
    expect(Reflect.set(ref, "label", "forged")).toBe(false);
    expect(Reflect.set(ref, "value", "forged")).toBe(false);
    expect(alert).toHaveTextContent(origin === "login" ? "audit-7" : "client-9");
    expectRequests(loginUrl, ...(origin === "login" ? [] : [diagnosticUrl]));
  });

  it.each([
    [500, "MALFORMED_RESPONSE"], [401, "MALFORMED_RESPONSE"], [200, "UNEXPECTED_RESPONSE"],
  ] as const)("reports HTTP %i once despite fallback and remount", async (status, category) => {
    const response = status === 401
      ? Response.json({ status, code: "LOGIN_REJECTED", message: "Rejected", loginFailureReferenceId: 42 }, { status })
      : new Response("private-body", { status });
    request.mockReset().mockResolvedValueOnce(response)
      .mockResolvedValueOnce(Response.json({ clientFailureReferenceId: "client-9" }, { status: 201 }));
    const source = vi.fn(() => { throw new Error("private-source"); });
    const renderer = vi.fn(() => { throw new Error("private-render"); });
    const options = { source, render: renderer };
    const host = render(login(options));
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("REQUEST_UNAVAILABLE");
    expect(alert).toHaveTextContent("Client failure reference");
    expect(alert).toHaveTextContent("client-9");
    expect(alert).not.toHaveTextContent(/private|Login failure reference|MALFORMED|UNEXPECTED/);
    host.rerender(login({ ...options, target }));
    host.unmount();
    render(login(options));
    expectRequests(loginUrl, diagnosticUrl);
    expect(JSON.parse(String(request.mock.calls[1][1]?.body))).toEqual({
      operation: "PASSWORD_LOGIN", clientApplication: "REACT", category, responseStatus: status,
    });
    expect(source.mock.calls).toEqual([["login.requestUnavailable"]]);
    expect(renderer).toHaveBeenCalledTimes(1);
  });

  it("cleans up unusable expiry once without diagnostics through renderer fallback", async () => {
    request.mockReset().mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockRejectedValueOnce(new Error("private cleanup"));
    const source = vi.fn(() => copy);
    const session = vi.fn();
    const renderer = vi.fn(() => null);
    render(<OrcaLogin branding={{ productName: "Host", supportingCopy: "Welcome" }}
      onSessionEstablished={session} errorPresentation={{ source, render: renderer }} />);
    submit();
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("REQUEST_UNAVAILABLE");
    expect(alert).toHaveTextContent(copy.title);
    expect(alert).not.toHaveTextContent(/reference|private/i);
    expectRequests(loginUrl, "/api/auth/logout");
    expect(request.mock.calls[1][1]).toMatchObject({ method: "POST", body: "{}" });
    expect(session).not.toHaveBeenCalled();
    expect(source.mock.calls).toEqual([["login.requestUnavailable"]]);
    expect(renderer).toHaveBeenCalledTimes(1);
  });
});
