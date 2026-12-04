export function EmptyState({ title = 'No records found', description }) {
  return (
    <div className="bg-bf-surface border border-bf-border rounded p-6 text-center">
      <p className="text-sm font-medium text-bf-text">{title}</p>
      {description && (
        <p className="mt-1 text-sm text-bf-muted">{description}</p>
      )}
    </div>
  );
}
