export function PaginationBar({
  page,
  size,
  totalElements,
  totalPages,
  first,
  last,
  disabled = false,
  onPageChange,
  onSizeChange,
}) {
  const displayTotalPages = Math.max(totalPages || 0, 1);

  return (
    <div className="bg-bf-surface border border-bf-border rounded px-4 py-3 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 text-xs text-bf-muted">
      <div className="tabular-nums">
        Page <strong className="text-bf-text">{page + 1}</strong> of{' '}
        <strong className="text-bf-text">{displayTotalPages}</strong> &bull;{' '}
        <strong className="text-bf-text">{totalElements}</strong> total{' '}
        {totalElements === 1 ? 'record' : 'records'}
      </div>

      <div className="flex items-center gap-3">
        {onSizeChange && (
          <label className="inline-flex items-center gap-1.5">
            <span>Rows:</span>
            <select
              aria-label="Rows per page"
              value={size}
              disabled={disabled}
              onChange={(e) => onSizeChange(Number(e.target.value))}
              className="px-2 py-1 text-xs bg-bf-surface text-bf-text border border-bf-border rounded focus:outline-none focus:border-bf-accent"
            >
              <option value={10}>10</option>
              <option value={20}>20</option>
              <option value={50}>50</option>
            </select>
          </label>
        )}

        <div className="flex items-center gap-1.5">
          <button
            type="button"
            disabled={disabled || first}
            onClick={() => onPageChange(page - 1)}
            className="px-3 py-1 text-xs font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover disabled:opacity-50 disabled:cursor-not-allowed"
          >
            Previous
          </button>
          <button
            type="button"
            disabled={disabled || last}
            onClick={() => onPageChange(page + 1)}
            className="px-3 py-1 text-xs font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover disabled:opacity-50 disabled:cursor-not-allowed"
          >
            Next
          </button>
        </div>
      </div>
    </div>
  );
}
