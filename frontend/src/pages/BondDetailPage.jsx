import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { getBondByIsin } from '../api/bondsApi';
import { AlertBanner } from '../components/common/AlertBanner';
import { LoadingState } from '../components/common/LoadingState';
import { PageHeader } from '../components/layout/PageHeader';
import { formatDecimal, formatPercent, formatTimestamp, rawDecimalTitle } from '../utils/formatters';

function DetailRow({ label, value, rawValue = null }) {
  return (
    <div className="py-2.5 flex flex-col sm:flex-row sm:justify-between gap-1 border-b border-bf-border last:border-b-0 text-sm">
      <dt className="text-bf-muted">{label}</dt>
      <dd
        className="font-medium text-bf-text tabular-nums break-all"
        title={rawValue !== null && rawValue !== undefined ? `Exact: ${rawValue}` : undefined}
      >
        {value ?? '—'}
      </dd>
    </div>
  );
}

export function BondDetailPage() {
  const { isin } = useParams();
  const navigate = useNavigate();

  const [bond, setBond] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError(null);

    getBondByIsin(isin)
      .then((data) => {
        if (!cancelled) {
          setBond(data);
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError({
            title: err.title || 'Unable to load bond',
            detail: err.detail || err.message,
          });
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [isin]);

  const openCalculator = (path) => {
    navigate(path, { state: { prefillBond: bond } });
  };

  return (
    <div>
      <PageHeader
        title={`Bond Details: ${isin}`}
        description="Registered fixed-rate bond term sheet."
        actions={
          <Link
            to="/bonds"
            className="px-3 py-1.5 text-sm font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
          >
            Back to Bonds
          </Link>
        }
      />

      {loading && <LoadingState message="Loading bond details..." />}

      {!loading && error && <AlertBanner title={error.title} detail={error.detail} />}

      {!loading && !error && bond && (
        <div className="space-y-6">
          <div className="bg-bf-surface border border-bf-border rounded p-4 flex flex-wrap items-center gap-2">
            <span className="text-xs font-medium text-bf-muted mr-2">Use in calculator:</span>
            <button
              type="button"
              onClick={() => openCalculator('/pricing')}
              className="px-3 py-1.5 text-xs font-medium text-white bg-bf-accent rounded hover:opacity-95"
            >
              Price Bond
            </button>
            <button
              type="button"
              onClick={() => openCalculator('/yield')}
              className="px-3 py-1.5 text-xs font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
            >
              Solve Yield
            </button>
            <button
              type="button"
              onClick={() => openCalculator('/risk')}
              className="px-3 py-1.5 text-xs font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
            >
              Run Risk
            </button>
            <Link
              to={`/history?isin=${encodeURIComponent(bond.isin)}`}
              className="px-3 py-1.5 text-xs font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
            >
              View History
            </Link>
          </div>

          <div className="bg-bf-surface border border-bf-border rounded p-4">
            <h2 className="text-sm font-semibold text-bf-text mb-2">Term Sheet</h2>
            <dl>
              <DetailRow label="Registry ID" value={bond.id} />
              <DetailRow label="ISIN" value={bond.isin} />
              <DetailRow label="Currency" value={bond.currency} />
              <DetailRow
                label="Face Value"
                value={formatDecimal(bond.faceValue, 4)}
                rawValue={bond.faceValue}
              />
              <DetailRow
                label="Coupon Rate"
                value={`${formatPercent(bond.couponRate, 4)} (${bond.couponRate})`}
                rawValue={bond.couponRate}
              />
              <DetailRow label="Coupon Frequency" value={bond.couponFrequency} />
              <DetailRow label="Day Count Convention" value={bond.dayCountConvention} />
              <DetailRow label="Business Day Convention" value={bond.businessDayConvention} />
              <DetailRow label="End of Month" value={bond.endOfMonth ? 'Yes' : 'No'} />
              <DetailRow label="Issue Date" value={bond.issueDate} />
              <DetailRow label="Maturity Date" value={bond.maturityDate} />
              <DetailRow label="First Coupon Date" value={bond.firstCouponDate || '—'} />
              <DetailRow
                label="Penultimate Coupon Date"
                value={bond.penultimateCouponDate || '—'}
              />
              <DetailRow label="Registered At" value={formatTimestamp(bond.createdAt)} />
            </dl>
          </div>
        </div>
      )}
    </div>
  );
}
