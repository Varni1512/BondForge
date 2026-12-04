export function MetricCard({ label, value, subValue = null, rawValue = null }) {
  return (
    <div className="bg-bf-surface border border-bf-border rounded p-4">
      <div className="text-xs font-medium text-bf-muted uppercase tracking-wide">
        {label}
      </div>
      <div
        className="mt-1 text-lg font-semibold text-bf-text tabular-nums break-words"
        title={rawValue !== null && rawValue !== undefined ? `Exact: ${rawValue}` : undefined}
      >
        {value}
      </div>
      {subValue && (
        <div className="mt-1 text-xs text-bf-muted tabular-nums">{subValue}</div>
      )}
    </div>
  );
}
