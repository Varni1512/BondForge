import { useEffect, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { PageHeader } from '../layout/PageHeader';
import { AlertBanner } from '../common/AlertBanner';
import { EmptyState } from '../common/EmptyState';
import { LoadingState } from '../common/LoadingState';
import { BondTermSheetFields } from '../bond/BondTermSheetFields';
import { MarketInputFields } from '../bond/MarketInputFields';
import {
  bondSummaryToFormValues,
  buildBondPayload,
  buildScheduleOptionsPayload,
  validateBondTermSheet,
  validateMarketInputs,
} from '../../utils/validators';

const INITIAL_BOND = {
  isin: '',
  faceValue: '',
  couponRate: '',
  issueDate: '',
  maturityDate: '',
  firstCouponDate: '',
  penultimateCouponDate: '',
  couponFrequency: 'SEMI_ANNUAL',
  dayCountConvention: 'ACT_ACT_ICMA',
  businessDayConvention: 'UNADJUSTED',
  endOfMonth: false,
  currency: 'USD',
};

const INITIAL_MARKET = {
  settlementDate: '',
  marketYield: '',
  targetPrice: '',
  priceType: 'CLEAN',
  compoundingConvention: 'PERIODIC',
  compoundingFrequency: '',
  scheduleDirection: 'BACKWARD',
  holidaysText: '',
  persist: false,
};

export function CalculatorWorkspace({
  title,
  description,
  mode,
  submitLabel,
  emptyTitle,
  emptyDescription,
  onCalculate,
  renderResult,
}) {
  const location = useLocation();
  const prefillBond = location.state?.prefillBond || null;

  const [bond, setBond] = useState(() => bondSummaryToFormValues(prefillBond) || INITIAL_BOND);
  const [market, setMarket] = useState(INITIAL_MARKET);
  const [fieldErrors, setFieldErrors] = useState({});
  const [apiError, setApiError] = useState(null);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);

  useEffect(() => {
    if (prefillBond) {
      setBond(bondSummaryToFormValues(prefillBond));
      setFieldErrors({});
      setApiError(null);
    }
  }, [prefillBond]);

  const handleBondChange = (field, value) => {
    setBond((prev) => ({ ...prev, [field]: value }));
    setFieldErrors((prev) => (prev[field] ? { ...prev, [field]: undefined } : prev));
  };

  const handleMarketChange = (field, value) => {
    setMarket((prev) => ({ ...prev, [field]: value }));
    setFieldErrors((prev) => (prev[field] ? { ...prev, [field]: undefined } : prev));
  };

  const handleReset = () => {
    setBond(INITIAL_BOND);
    setMarket(INITIAL_MARKET);
    setFieldErrors({});
    setApiError(null);
    setResult(null);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (loading) {
      return;
    }

    const bondErrors = validateBondTermSheet(bond);
    const marketErrors = validateMarketInputs(market, bond, mode);
    const combinedErrors = { ...bondErrors, ...marketErrors };

    if (Object.keys(combinedErrors).length > 0) {
      setFieldErrors(combinedErrors);
      setApiError(null);
      return;
    }

    setFieldErrors({});
    setApiError(null);
    setLoading(true);

    try {
      const compFreq = market.compoundingFrequency.trim()
        ? Number.parseInt(market.compoundingFrequency.trim(), 10)
        : null;

      const basePayload = {
        bond: buildBondPayload(bond),
        settlementDate: market.settlementDate,
        compoundingFrequency: compFreq,
        compoundingConvention: market.compoundingConvention,
        scheduleOptions: buildScheduleOptionsPayload(market),
        persist: Boolean(market.persist),
      };

      const payload =
        mode === 'yield'
          ? {
              ...basePayload,
              targetPrice: market.targetPrice.trim(),
              priceType: market.priceType,
            }
          : {
              ...basePayload,
              marketYield: market.marketYield.trim(),
            };

      const response = await onCalculate(payload);
      setResult(response);
    } catch (err) {
      setApiError({
        title: err.title || 'Calculation Failed',
        detail: err.detail || err.message || 'An unexpected error occurred.',
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <PageHeader title={title} description={description} />

      {prefillBond && (
        <div className="mb-4 bg-bf-surface border border-bf-border rounded px-4 py-2.5 text-xs text-bf-muted">
          Prefilled bond term sheet from registered bond{' '}
          <strong className="text-bf-text">{prefillBond.isin}</strong>.
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <form onSubmit={handleSubmit} noValidate className="lg:col-span-5 space-y-4">
          <BondTermSheetFields values={bond} errors={fieldErrors} onChange={handleBondChange} />
          <MarketInputFields
            mode={mode}
            values={market}
            errors={fieldErrors}
            onChange={handleMarketChange}
          />

          <div className="flex items-center gap-3">
            <button
              type="submit"
              disabled={loading}
              className="px-4 py-2 text-sm font-medium text-white bg-bf-accent rounded hover:opacity-95 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {loading ? 'Calculating...' : submitLabel}
            </button>
            <button
              type="button"
              onClick={handleReset}
              disabled={loading}
              className="px-4 py-2 text-sm font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover disabled:opacity-50"
            >
              Reset
            </button>
          </div>
        </form>

        <section aria-label="Calculation results" className="lg:col-span-7 space-y-4">
          {apiError && <AlertBanner title={apiError.title} detail={apiError.detail} />}

          {loading ? (
            <LoadingState message="Running calculation on BondForge engine..." />
          ) : result ? (
            renderResult(result)
          ) : (
            <EmptyState title={emptyTitle} description={emptyDescription} />
          )}
        </section>
      </div>
    </div>
  );
}
