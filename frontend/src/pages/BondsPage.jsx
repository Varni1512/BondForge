import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { createBond, getBondByIsin, getBonds } from '../api/bondsApi';
import { BondTermSheetFields } from '../components/bond/BondTermSheetFields';
import { AlertBanner } from '../components/common/AlertBanner';
import { EmptyState } from '../components/common/EmptyState';
import { LoadingState } from '../components/common/LoadingState';
import { PaginationBar } from '../components/common/PaginationBar';
import { PageHeader } from '../components/layout/PageHeader';
import { formatDecimal, formatPercent, formatTimestamp, rawDecimalTitle } from '../utils/formatters';
import { buildBondPayload, validateBondTermSheet } from '../utils/validators';

const INITIAL_BOND_FORM = {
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

const BOND_SORT_OPTIONS = [
  { value: 'createdAt', label: 'Created At' },
  { value: 'isin', label: 'ISIN' },
  { value: 'maturityDate', label: 'Maturity Date' },
  { value: 'issueDate', label: 'Issue Date' },
  { value: 'couponRate', label: 'Coupon Rate' },
  { value: 'faceValue', label: 'Face Value' },
];

export function BondsPage() {
  const navigate = useNavigate();

  const [pageData, setPageData] = useState(null);
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState('DESC');
  const [loadingList, setLoadingList] = useState(true);
  const [listError, setListError] = useState(null);

  const [lookupIsin, setLookupIsin] = useState('');
  const [lookupLoading, setLookupLoading] = useState(false);

  const [showRegister, setShowRegister] = useState(false);
  const [bondForm, setBondForm] = useState(INITIAL_BOND_FORM);
  const [formErrors, setFormErrors] = useState({});
  const [registerLoading, setRegisterLoading] = useState(false);
  const [registerError, setRegisterError] = useState(null);
  const [registerSuccess, setRegisterSuccess] = useState(null);

  const fetchBonds = useCallback(async () => {
    setLoadingList(true);
    setListError(null);
    try {
      const data = await getBonds({ page, size, sortBy, sortDir });
      setPageData(data);
    } catch (err) {
      setListError({
        title: err.title || 'Unable to load bonds',
        detail: err.detail || err.message,
      });
    } finally {
      setLoadingList(false);
    }
  }, [page, size, sortBy, sortDir]);

  useEffect(() => {
    fetchBonds();
  }, [fetchBonds]);

  const handleFormChange = (field, value) => {
    setBondForm((prev) => ({ ...prev, [field]: value }));
    setFormErrors((prev) => (prev[field] ? { ...prev, [field]: undefined } : prev));
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    if (registerLoading) {
      return;
    }

    const errors = validateBondTermSheet(bondForm);
    if (Object.keys(errors).length > 0) {
      setFormErrors(errors);
      setRegisterError(null);
      return;
    }

    setFormErrors({});
    setRegisterError(null);
    setRegisterSuccess(null);
    setRegisterLoading(true);

    try {
      const created = await createBond(buildBondPayload(bondForm));
      setRegisterSuccess(`Registered bond ${created.isin} (ID ${created.id}).`);
      setBondForm(INITIAL_BOND_FORM);
      setShowRegister(false);
      setPage(0);
      await fetchBonds();
    } catch (err) {
      setRegisterError({
        title: err.title || 'Registration Failed',
        detail: err.detail || err.message,
      });
    } finally {
      setRegisterLoading(false);
    }
  };

  const handleLookupSubmit = async (e) => {
    e.preventDefault();
    const trimmed = lookupIsin.trim().toUpperCase();
    if (!trimmed || lookupLoading) {
      return;
    }
    setLookupLoading(true);
    setListError(null);
    try {
      const found = await getBondByIsin(trimmed);
      navigate(`/bonds/${encodeURIComponent(found.isin)}`);
    } catch (err) {
      setListError({
        title: err.title || 'Lookup Failed',
        detail: err.detail || err.message,
      });
    } finally {
      setLookupLoading(false);
    }
  };

  const openCalculator = (path, bond) => {
    navigate(path, { state: { prefillBond: bond } });
  };

  return (
    <div className="space-y-6">
      <PageHeader
        title="Bond Registry"
        description="Register fixed-rate bond term sheets and browse saved instruments."
        actions={
          <button
            type="button"
            onClick={() => {
              setShowRegister((prev) => !prev);
              setRegisterError(null);
            }}
            className="px-4 py-2 text-sm font-medium text-white bg-bf-accent rounded hover:opacity-95"
          >
            {showRegister ? 'Close Registration Form' : 'Register Bond'}
          </button>
        }
      />

      {registerSuccess && (
        <AlertBanner title="Bond Registered" detail={registerSuccess} variant="info" />
      )}

      {showRegister && (
        <form onSubmit={handleRegisterSubmit} noValidate className="space-y-4">
          {registerError && (
            <AlertBanner title={registerError.title} detail={registerError.detail} />
          )}
          <BondTermSheetFields
            values={bondForm}
            errors={formErrors}
            onChange={handleFormChange}
          />
          <div className="flex items-center gap-3">
            <button
              type="submit"
              disabled={registerLoading}
              className="px-4 py-2 text-sm font-medium text-white bg-bf-accent rounded hover:opacity-95 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {registerLoading ? 'Registering...' : 'Save Bond'}
            </button>
            <button
              type="button"
              disabled={registerLoading}
              onClick={() => {
                setBondForm(INITIAL_BOND_FORM);
                setFormErrors({});
                setRegisterError(null);
              }}
              className="px-4 py-2 text-sm font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover disabled:opacity-50"
            >
              Reset
            </button>
          </div>
        </form>
      )}

      <div className="bg-bf-surface border border-bf-border rounded p-4 flex flex-col lg:flex-row lg:items-end justify-between gap-4">
        <form onSubmit={handleLookupSubmit} className="flex flex-wrap items-end gap-2">
          <div>
            <label htmlFor="bond-lookup-isin" className="block text-xs font-medium text-bf-text mb-1">
              Lookup by exact ISIN
            </label>
            <input
              id="bond-lookup-isin"
              type="text"
              value={lookupIsin}
              onChange={(e) => setLookupIsin(e.target.value)}
              placeholder="US912828ZT04"
              className="px-3 py-1.5 text-sm bg-bf-surface text-bf-text border border-bf-border rounded uppercase focus:outline-none focus:border-bf-accent"
            />
          </div>
          <button
            type="submit"
            disabled={lookupLoading || !lookupIsin.trim()}
            className="px-3 py-1.5 text-sm font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover disabled:opacity-50"
          >
            {lookupLoading ? 'Searching...' : 'Find Bond'}
          </button>
        </form>

        <div className="flex flex-wrap items-end gap-3">
          <div>
            <label htmlFor="bonds-sort-by" className="block text-xs font-medium text-bf-text mb-1">
              Sort By
            </label>
            <select
              id="bonds-sort-by"
              value={sortBy}
              onChange={(e) => {
                setSortBy(e.target.value);
                setPage(0);
              }}
              className="px-3 py-1.5 text-sm bg-bf-surface text-bf-text border border-bf-border rounded focus:outline-none focus:border-bf-accent"
            >
              {BOND_SORT_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="bonds-sort-dir" className="block text-xs font-medium text-bf-text mb-1">
              Order
            </label>
            <select
              id="bonds-sort-dir"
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

      {listError && <AlertBanner title={listError.title} detail={listError.detail} />}

      {loadingList ? (
        <LoadingState message="Loading registered bonds..." />
      ) : !pageData || pageData.content.length === 0 ? (
        <EmptyState
          title="No registered bonds found"
          description="Register a bond term sheet above to save it in the registry."
        />
      ) : (
        <div className="space-y-3">
          <div className="bg-bf-surface border border-bf-border rounded overflow-x-auto">
            <table className="min-w-full text-xs text-left border-collapse">
              <thead>
                <tr className="bg-bf-bg border-b border-bf-border text-bf-muted uppercase">
                  <th className="px-3 py-2.5 font-medium">ISIN</th>
                  <th className="px-3 py-2.5 font-medium">Currency</th>
                  <th className="px-3 py-2.5 font-medium text-right">Face Value</th>
                  <th className="px-3 py-2.5 font-medium text-right">Coupon Rate</th>
                  <th className="px-3 py-2.5 font-medium">Frequency</th>
                  <th className="px-3 py-2.5 font-medium">Day Count</th>
                  <th className="px-3 py-2.5 font-medium">Issue Date</th>
                  <th className="px-3 py-2.5 font-medium">Maturity Date</th>
                  <th className="px-3 py-2.5 font-medium">Registered</th>
                  <th className="px-3 py-2.5 font-medium text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-bf-border">
                {pageData.content.map((bond) => (
                  <tr key={bond.id || bond.isin} className="hover:bg-bf-hover">
                    <td className="px-3 py-2.5 font-medium whitespace-nowrap">
                      <Link
                        to={`/bonds/${encodeURIComponent(bond.isin)}`}
                        className="text-bf-accent hover:underline"
                      >
                        {bond.isin}
                      </Link>
                    </td>
                    <td className="px-3 py-2.5">{bond.currency}</td>
                    <td
                      className="px-3 py-2.5 text-right tabular-nums"
                      title={rawDecimalTitle(bond.faceValue)}
                    >
                      {formatDecimal(bond.faceValue, 2)}
                    </td>
                    <td
                      className="px-3 py-2.5 text-right tabular-nums"
                      title={rawDecimalTitle(bond.couponRate)}
                    >
                      {formatPercent(bond.couponRate, 4)}
                    </td>
                    <td className="px-3 py-2.5 whitespace-nowrap">{bond.couponFrequency}</td>
                    <td className="px-3 py-2.5 whitespace-nowrap">{bond.dayCountConvention}</td>
                    <td className="px-3 py-2.5 tabular-nums whitespace-nowrap">{bond.issueDate}</td>
                    <td className="px-3 py-2.5 tabular-nums whitespace-nowrap">{bond.maturityDate}</td>
                    <td className="px-3 py-2.5 tabular-nums whitespace-nowrap text-bf-muted">
                      {formatTimestamp(bond.createdAt)}
                    </td>
                    <td className="px-3 py-2.5 text-right whitespace-nowrap">
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => openCalculator('/pricing', bond)}
                          className="px-2 py-1 text-xs text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
                        >
                          Price
                        </button>
                        <button
                          type="button"
                          onClick={() => openCalculator('/yield', bond)}
                          className="px-2 py-1 text-xs text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
                        >
                          Yield
                        </button>
                        <button
                          type="button"
                          onClick={() => openCalculator('/risk', bond)}
                          className="px-2 py-1 text-xs text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
                        >
                          Risk
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <PaginationBar
            page={pageData.page}
            size={pageData.size}
            totalElements={pageData.totalElements}
            totalPages={pageData.totalPages}
            first={pageData.first}
            last={pageData.last}
            disabled={loadingList}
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
