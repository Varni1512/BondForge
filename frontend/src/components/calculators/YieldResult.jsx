import { MetricCard } from '../common/MetricCard';
import { formatDecimal, formatPercent } from '../../utils/formatters';

export function YieldResult({ result }) {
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
          Price Type: <strong className="text-bf-text">{result.priceType}</strong>
        </span>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <MetricCard
          label="Yield to Maturity"
          value={formatPercent(result.yieldToMaturity, 6)}
          subValue={`Decimal: ${result.yieldToMaturity}`}
          rawValue={result.yieldToMaturity}
        />
        <MetricCard
          label="Target Price"
          value={formatDecimal(result.targetPrice, 6)}
          subValue={`${result.priceType} • ${result.compoundingConvention}${
            result.compoundingFrequency ? ` (${result.compoundingFrequency}/yr)` : ''
          }`}
          rawValue={result.targetPrice}
        />
      </div>
    </div>
  );
}
