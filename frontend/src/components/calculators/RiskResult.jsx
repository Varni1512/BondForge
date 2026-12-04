import { MetricCard } from '../common/MetricCard';
import { formatCurrencyAmount, formatDecimal, formatPercent } from '../../utils/formatters';

export function RiskResult({ result }) {
  if (!result) {
    return null;
  }

  return (
    <div className="space-y-4">
      <div className="bg-bf-surface border border-bf-border rounded px-4 py-3 flex flex-wrap items-center justify-between gap-2 text-xs text-bf-muted">
        <span>
          ISIN: <strong className="text-bf-text">{result.isin}</strong>
        </span>
        <span>
          Settlement: <strong className="text-bf-text">{result.settlementDate}</strong>
        </span>
        <span>
          Yield: <strong className="text-bf-text tabular-nums">{formatPercent(result.marketYield, 4)}</strong>
        </span>
        <span>
          Basis:{' '}
          <strong className="text-bf-text">
            {result.compoundingConvention}
            {result.effectiveCompoundingFrequency ? ` (${result.effectiveCompoundingFrequency}/yr)` : ''}
          </strong>
        </span>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <MetricCard
          label="Macaulay Duration"
          value={`${formatDecimal(result.macaulayDuration, 6)} yrs`}
          rawValue={result.macaulayDuration}
        />
        <MetricCard
          label="Modified Duration"
          value={`${formatDecimal(result.modifiedDuration, 6)} yrs`}
          rawValue={result.modifiedDuration}
        />
        <MetricCard
          label="Convexity"
          value={formatDecimal(result.convexity, 6)}
          rawValue={result.convexity}
        />
        <MetricCard
          label="DV01"
          value={formatCurrencyAmount(result.dv01, result.currency, 6)}
          subValue={`Per 100: ${formatDecimal(result.dv01Per100, 6)}`}
          rawValue={result.dv01}
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        <MetricCard
          label="Clean Price"
          value={formatCurrencyAmount(result.cleanPrice, result.currency, 4)}
          rawValue={result.cleanPrice}
        />
        <MetricCard
          label="Dirty Price"
          value={formatCurrencyAmount(result.dirtyPrice, result.currency, 4)}
          rawValue={result.dirtyPrice}
        />
        <MetricCard
          label="Accrued Interest"
          value={formatCurrencyAmount(result.accruedInterest, result.currency, 4)}
          rawValue={result.accruedInterest}
        />
      </div>
    </div>
  );
}
