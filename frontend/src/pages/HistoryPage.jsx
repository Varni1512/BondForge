import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  getPricingHistory,
  getRiskHistory,
  getYieldHistory,
} from '../api/historyApi';
import { AlertBanner } from '../components/common/AlertBanner';
import { EmptyState } from '../components/common/EmptyState';
import { LoadingState } from '../components/common/LoadingState';
import { PaginationBar } from '../components/common/PaginationBar';
import { PageHeader } from '../components/layout/PageHeader';
import {
  formatDecimal,
  formatPercent,
  formatTimestamp,
  rawDecimalTitle,
} from '../utils/formatters';

const TABS = [
  {
    id: 'pricing',
    label: 'Pricing History',
    fetcher: getPricingHistory,
    sortFields: [
      { value: 'createdAt', label: 'Created At' },
      { value: 'settlementDate', label: 'Settlement Date' },
      { value: 'isin', label: 'ISIN' },
      { value: 'dirtyPrice', label: 'Dirty Price' },
      { value: 'cleanPrice', label: 'Clean Price' },
      { value: 'marketYield', label: 'Market Yield' },
    ],
  },
  {
    id: 'yields',
    label: 'Yield History',
    fetcher: getYieldHistory,
    sortFields: [
      { value: 'createdAt', label: 'Created At' },
      { value: 'settlementDate', label: 'Settlement Date' },
      { value: 'isin', label: 'ISIN' },
      { value: 'yieldToMaturity', label: 'Yield to Maturity' },
      { value: 'targetPrice', label: 'Target Price' },
    ],
  },
  {
    id: 'risk',
    label: 'Risk History',
    fetcher: getRiskHistory,
    sortFields: [
      { value: 'createdAt', label: 'Created At' },
      { value: 'settlementDate', label: 'Settlement Date' },
      { value: 'isin', label: 'ISIN' },
      { value: 'macaulayDuration', label: 'Macaulay Duration' },
      { value: 'modifiedDuration', label: 'Modified Duration' },
      { value: 'convexity', label: 'Convexity' },
      { value: 'dv01', label: 'DV01' },
    ],
  },
];

export function HistoryPage() {
  const [searchParams] = useSearchParams();
  const initialIsin = searchParams.get('isin') || '';

  const [activeTab, setActiveTab] = useState('pricing');
  const [isinInput, setIsinInput] = useState(initialIsin);
  const [appliedIsin, setAppliedIsin] = useState(initialIsin);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState('DESC');

  const [pageData, setPageData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const tabConfig = TABS.find((t) => t.id === activeTab) || TABS[0];

  const fetchHistory = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await tabConfig.fetcher({
        isin: appliedIsin,
        page,
        size,
        sortBy,
        sortDir,
      });
      setPageData(data);
    } catch (err) {
      setError({
        title: err.title || 'Unable to load history',
        detail: err.detail || err.message,
      });
    } finally {
      setLoading(false);
    }
  }, [tabConfig, appliedIsin, page, size, sortBy, sortDir]);

  useEffect(() => {
    fetchHistory();
  }, [fetchHistory]);

  const handleTabChange = (tabId) => {
    setActiveTab(tabId);
    setPage(0);
    setSortBy('createdAt');
    setSortDir('DESC');
  };

  const handleFilterSubmit = (e) => {
    e.preventDefault();
    setAppliedIsin(isinInput.trim().toUpperCase());
    setPage(0);
  };

  const handleClearFilter = () => {
    setIsinInput('');
    setAppliedIsin('');
    setPage(0);
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Calculation History"
        description="Review persisted pricing, yield, and risk analytics records."
      />

      <div
        role="tablist"
        aria-label="History categories"
        className="flex flex-wrap border-b border-bf-border gap-1"
      >
        {TABS.map((tab) => {
          const isActive = tab.id === activeTab;
          return (
            <button
              key={tab.id}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => handleTabChange(tab.id)}
              className={[
                'px-4 py-2 text-sm font-medium border-b-2 transition-colors',
                isActive
                  ? 'border-bf-accent text-bf-accent'
                  : 'border-transparent text-bf-muted hover:text-bf-text',
              ].join(' ')}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      <div className="bg-bf-surface border border-bf-border rounded p-4 flex flex-col lg:flex-row lg:items-end justify-between gap-4">
        <form onSubmit={handleFilterSubmit} className="flex flex-wrap items-end gap-2">
          <div>
            <label htmlFor="history-isin-filter" className="block text-xs font-medium text-bf-text mb-1">
              Filter by ISIN (optional)
            </label>
            <input
              id="history-isin-filter"
              type="text"
              value={isinInput}
              onChange={(e) => setIsinInput(e.target.value)}
              placeholder="US912828ZT04"
              className="px-3 py-1.5 text-sm bg-bf-surface text-bf-text border border-bf-border rounded uppercase focus:outline-none focus:border-bf-accent"
            />
          </div>
          <button
            type="submit"
            className="px-3 py-1.5 text-sm font-medium text-white bg-bf-accent rounded hover:opacity-95"
          >
            Filter
          </button>
          {appliedIsin && (
            <button
              type="button"
              onClick={handleClearFilter}
              className="px-3 py-1.5 text-sm font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
            >
              Clear
            </button>
          )}
        </form>

        <div className="flex flex-wrap items-end gap-3">
          <div>
            <label htmlFor="history-sort-by" className="block text-xs font-medium text-bf-text mb-1">
              Sort By
            </label>
            <select
              id="history-sort-by"
              value={sortBy}
              onChange={(e) => {
                setSortBy(e.target.value);
                setPage(0);
              }}
              className="px-3 py-1.5 text-sm bg-bf-surface text-bf-text border border-bf-border rounded focus:outline-none focus:border-bf-accent"
            >
              {tabConfig.sortFields.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="history-sort-dir" className="block text-xs font-medium text-bf-text mb-1">
              Order
            </label>
            <select
              id="history-sort-dir"
              value={sortDir}
              onChange={(e) => {
                setSortDir(e.target.value);
                setPage(0);
              }}
              className="px-3 py-1.5 text-sm bg-bf-surface text-bf-text border border-bf-border rounded focus:outline-none focus:border-bf-accent"
            >
              <option value="DESC">Descending</option>
              <option value="ASC">Ascending</option>
            </select>
          </div>
        </div>
      </div>

      {error && <AlertBanner title={error.title} detail={error.detail} />}

      {loading ? (
        <LoadingState message={`Loading ${tabConfig.label.toLowerCase()}...`} />
      ) : !pageData || pageData.content.length === 0 ? (
        <EmptyState
          title={`No ${tabConfig.label.toLowerCase()} records`}
          description="Persist a calculation from the Pricing, Yield, or Risk calculator to see records here."
        />
      ) : (
        <div className="space-y-3">
          <div className="bg-bf-surface border border-bf-border rounded overflow-x-auto">
            {activeTab === 'pricing' && <PricingHistoryTable rows={pageData.content} />}
            {activeTab === 'yields' && <YieldHistoryTable rows={pageData.content} />}
            {activeTab === 'risk' && <RiskHistoryTable rows={pageData.content} />}
          </div>

          <PaginationBar
            page={pageData.page}
            size={pageData.size}
            totalElements={pageData.totalElements}
            totalPages={pageData.totalPages}
            first={pageData.first}
            last={pageData.last}
            disabled={loading}
            onPageChange={setPage}
            onSizeChange={(newSize) => {
              setSize(newSize);
              setPage(0);
            }}
          />
        </div>
      )}
    </div>
  );
}

function PricingHistoryTable({ rows }) {
  return (
    <table className="min-w-full text-xs text-left border-collapse">
      <thead>
        <tr className="bg-bf-bg border-b border-bf-border text-bf-muted uppercase">
          <th className="px-3 py-2.5 font-medium">ISIN</th>
          <th className="px-3 py-2.5 font-medium">Settlement</th>
          <th className="px-3 py-2.5 font-medium text-right">Yield</th>
          <th className="px-3 py-2.5 font-medium">Basis</th>
          <th className="px-3 py-2.5 font-medium text-right">Clean Price</th>
          <th className="px-3 py-2.5 font-medium text-right">Dirty Price</th>
          <th className="px-3 py-2.5 font-medium text-right">Accrued</th>
          <th className="px-3 py-2.5 font-medium text-right">Flows</th>
          <th className="px-3 py-2.5 font-medium">Recorded At</th>
        </tr>
      </thead>
      <tbody className="divide-y divide-bf-border">
        {rows.map((row) => (
          <tr key={row.id} className="hover:bg-bf-hover">
            <td className="px-3 py-2.5 font-medium whitespace-nowrap">{row.isin}</td>
            <td className="px-3 py-2.5 tabular-nums whitespace-nowrap">{row.settlementDate}</td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.marketYield)}>
              {formatPercent(row.marketYield, 4)}
            </td>
            <td className="px-3 py-2.5 whitespace-nowrap">
              {row.compoundingConvention}
              {row.effectiveCompoundingFrequency ? ` (${row.effectiveCompoundingFrequency})` : ''}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.cleanPrice)}>
              {row.currency} {formatDecimal(row.cleanPrice, 4)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.dirtyPrice)}>
              {row.currency} {formatDecimal(row.dirtyPrice, 4)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.accruedInterest)}>
              {formatDecimal(row.accruedInterest, 4)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums">{row.cashFlowCount}</td>
            <td className="px-3 py-2.5 tabular-nums whitespace-nowrap text-bf-muted">
              {formatTimestamp(row.createdAt)}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function YieldHistoryTable({ rows }) {
  return (
    <table className="min-w-full text-xs text-left border-collapse">
      <thead>
        <tr className="bg-bf-bg border-b border-bf-border text-bf-muted uppercase">
          <th className="px-3 py-2.5 font-medium">ISIN</th>
          <th className="px-3 py-2.5 font-medium">Settlement</th>
          <th className="px-3 py-2.5 font-medium text-right">Target Price</th>
          <th className="px-3 py-2.5 font-medium">Price Type</th>
          <th className="px-3 py-2.5 font-medium">Basis</th>
          <th className="px-3 py-2.5 font-medium text-right">YTM</th>
          <th className="px-3 py-2.5 font-medium">Recorded At</th>
        </tr>
      </thead>
      <tbody className="divide-y divide-bf-border">
        {rows.map((row) => (
          <tr key={row.id} className="hover:bg-bf-hover">
            <td className="px-3 py-2.5 font-medium whitespace-nowrap">{row.isin}</td>
            <td className="px-3 py-2.5 tabular-nums whitespace-nowrap">{row.settlementDate}</td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.targetPrice)}>
              {formatDecimal(row.targetPrice, 4)}
            </td>
            <td className="px-3 py-2.5">{row.priceType}</td>
            <td className="px-3 py-2.5 whitespace-nowrap">
              {row.compoundingConvention}
              {row.compoundingFrequency ? ` (${row.compoundingFrequency})` : ''}
            </td>
            <td
              className="px-3 py-2.5 text-right tabular-nums font-medium"
              title={rawDecimalTitle(row.yieldToMaturity)}
            >
              {formatPercent(row.yieldToMaturity, 6)}
            </td>
            <td className="px-3 py-2.5 tabular-nums whitespace-nowrap text-bf-muted">
              {formatTimestamp(row.createdAt)}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function RiskHistoryTable({ rows }) {
  return (
    <table className="min-w-full text-xs text-left border-collapse">
      <thead>
        <tr className="bg-bf-bg border-b border-bf-border text-bf-muted uppercase">
          <th className="px-3 py-2.5 font-medium">ISIN</th>
          <th className="px-3 py-2.5 font-medium">Settlement</th>
          <th className="px-3 py-2.5 font-medium text-right">Yield</th>
          <th className="px-3 py-2.5 font-medium text-right">Macaulay</th>
          <th className="px-3 py-2.5 font-medium text-right">Modified</th>
          <th className="px-3 py-2.5 font-medium text-right">Convexity</th>
          <th className="px-3 py-2.5 font-medium text-right">DV01</th>
          <th className="px-3 py-2.5 font-medium">Recorded At</th>
        </tr>
      </thead>
      <tbody className="divide-y divide-bf-border">
        {rows.map((row) => (
          <tr key={row.id} className="hover:bg-bf-hover">
            <td className="px-3 py-2.5 font-medium whitespace-nowrap">{row.isin}</td>
            <td className="px-3 py-2.5 tabular-nums whitespace-nowrap">{row.settlementDate}</td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.marketYield)}>
              {formatPercent(row.marketYield, 4)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.macaulayDuration)}>
              {formatDecimal(row.macaulayDuration, 6)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.modifiedDuration)}>
              {formatDecimal(row.modifiedDuration, 6)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.convexity)}>
              {formatDecimal(row.convexity, 6)}
            </td>
            <td className="px-3 py-2.5 text-right tabular-nums" title={rawDecimalTitle(row.dv01)}>
              {row.currency} {formatDecimal(row.dv01, 6)}
            </td>
            <td className="px-3 py-2.5 tabular-nums whitespace-nowrap text-bf-muted">
              {formatTimestamp(row.createdAt)}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
