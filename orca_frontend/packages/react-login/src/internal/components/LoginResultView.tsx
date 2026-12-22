import { Component, isValidElement, useLayoutEffect, useRef, useState, type ReactElement, type ReactNode } from "react";
import { createPortal } from "react-dom";
import { errorOption, type OrcaLoginErrorOptions, type OrcaLoginErrorView } from "../errors/loginError";

export type VisibleResult =
  | { kind: "success" }
  | { kind: "error"; attempt: number; view: OrcaLoginErrorView };

type Props = {
  result: VisibleResult | null;
  options?: OrcaLoginErrorOptions;
};

export default function LoginResultView({ result, options }: Props) {
  if (!result) return null;
  if (result.kind === "success") {
    return (
      <div className="orca-login-result success" role="status">
        <p className="result-label">Request accepted</p>
        <h2>Login request succeeded</h2>
        <p>The server accepted this login request.</p>
      </div>
    );
  }
  return <ErrorRegion key={result.attempt} view={result.view} options={options} />;
}

function DefaultError({ view }: { view: OrcaLoginErrorView }) {
  return (
    <div className="orca-login-result error">
      <p className="result-label">{view.code}</p>
      <h2>{view.title}</h2>
      {view.paragraphs.map((line, index) => <p key={index}>{line}</p>)}
      {view.supportReference && (
        <p className="reference">
          <span>{view.supportReference.label}</span>
          <code>{view.supportReference.value}</code>
        </p>
      )}
    </div>
  );
}

const claimed = new WeakSet<HTMLElement>();

function useDestination(target?: HTMLElement | null) {
  // Wait for the commit-time claim before mounting a consumer subtree.
  const [destination, setDestination] = useState<HTMLElement | null | undefined>();
  useLayoutEffect(() => {
    if (!target || target.ownerDocument !== document || !target.isConnected ||
        claimed.has(target) || target.hasChildNodes()) {
      setDestination(null);
      return;
    }

    claimed.add(target);
    setDestination(target);
    const observer = new MutationObserver(() => {
      if (!target.isConnected || target.ownerDocument !== document) {
        observer.disconnect();
        setDestination(null);
      }
    });
    observer.observe(document, { subtree: true, childList: true });
    return () => {
      observer.disconnect();
      claimed.delete(target);
    };
  }, [target]);
  return destination;
}

type RegionProps = { view: OrcaLoginErrorView; options?: OrcaLoginErrorOptions };

function ErrorRegion({ view, options }: RegionProps) {
  const destination = useDestination(errorOption(options, "target"));
  const prepared = useRef(false);
  const [output, setOutput] = useState<ReactElement | null>(null);

  // Prepare once per keyed attempt, outside React's render recovery loop.
  useLayoutEffect(() => {
    if (prepared.current) return;
    prepared.current = true;
    const render = errorOption(options, "render");
    try {
      const element: unknown = render?.(view);
      if (isValidElement(element)) {
        setOutput(element);
        return;
      }
      if (element instanceof Promise) void element.catch(() => undefined);
    } catch {
      // Consumer errors never become diagnostics or user-visible text.
    }
    setOutput(<DefaultError view={view} />);
  }, [options, view]);

  if (destination === undefined || !output) return null;
  return (
    <RenderBoundary destination={destination} view={view}>
      {output}
    </RenderBoundary>
  );
}

// Keep the failure latch above the portal so a move cannot retry a failed renderer.
class RenderBoundary extends Component<{
  destination: HTMLElement | null;
  view: OrcaLoginErrorView;
  children: ReactNode;
}> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  render() {
    const { destination, view, children } = this.props;
    const alert = (
      <div role="alert">
        {this.state.failed ? <DefaultError view={view} /> : children}
      </div>
    );
    return destination ? createPortal(alert, destination) : alert;
  }
}
