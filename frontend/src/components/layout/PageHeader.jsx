export function PageHeader({ title, description, actions = null }) {
  return (
    <div className="mb-6 pb-4 border-b border-bf-border flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
      <div>
        <h1 className="text-xl font-semibold text-bf-text tracking-tight">{title}</h1>
        {description && (
          <p className="mt-1 text-sm text-bf-muted">{description}</p>
        )}
      </div>
      {actions && <div className="flex items-center gap-2">{actions}</div>}
    </div>
  );
}
