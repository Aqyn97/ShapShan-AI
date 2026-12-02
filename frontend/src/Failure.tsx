import { useState, useEffect } from "react";
import { ApiError } from "./api";
export function Failure({ error, retry }: { error: Error; retry: () => void }) {
  const seconds = error instanceof ApiError ? error.retryAfter : 0;
  const [until] = useState(() => Date.now() + seconds * 1000);
  const [remaining, setRemaining] = useState(seconds);
  useEffect(() => {
    if (!seconds) return;
    const timer = window.setInterval(
      () => setRemaining(Math.max(0, Math.ceil((until - Date.now()) / 1000))),
      1000,
    );
    return () => window.clearInterval(timer);
  }, [seconds, until]);
  return (
    <div className="state-box error" role="alert">
      <h2>We couldn’t complete that request.</h2>
      <p>{error.message}</p>
      <button className="button" disabled={remaining > 0} onClick={retry}>
        {remaining > 0 ? `Retry in ${remaining}s` : "Try again"}
      </button>
    </div>
  );
}
