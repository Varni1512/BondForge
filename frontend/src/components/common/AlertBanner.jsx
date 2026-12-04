export function AlertBanner({ title = 'Error', detail, variant = 'error' }) {
  if (!detail && !title) {
    return null;
  }

  const styles =
    variant === 'error'
      ? 'bg-red-50 border-red-200 text-red-900'
      : 'bg-bf-surface border-bf-border text-bf-text';

  return (
    <div role="alert" className={`border rounded px-4 py-3 text-sm ${styles}`}>
      <div className="font-semibold">{title}</div>
      {detail && <div className="mt-0.5 text-sm">{detail}</div>}
    </div>
  );
}
