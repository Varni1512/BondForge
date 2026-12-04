export function LoadingState({ message = 'Loading...' }) {
  return (
    <div
      role="status"
      className="bg-bf-surface border border-bf-border rounded p-6 text-sm text-bf-muted"
    >
      {message}
    </div>
  );
}
