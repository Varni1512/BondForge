import {
  BUSINESS_DAY_CONVENTIONS,
  COUPON_FREQUENCIES,
  DAY_COUNT_CONVENTIONS,
} from '../../constants/bondEnums';

const INPUT_CLASS =
  'w-full px-3 py-1.5 text-sm bg-bf-surface text-bf-text border border-bf-border rounded focus:outline-none focus:border-bf-accent';

function Field({ id, label, error, required = false, children }) {
  return (
    <div>
      <label htmlFor={id} className="block text-xs font-medium text-bf-text mb-1">
        {label}
        {required && <span className="text-red-600 ml-0.5">*</span>}
      </label>
      {children}
      {error && <p className="mt-1 text-xs text-red-700">{error}</p>}
    </div>
  );
}

export function BondTermSheetFields({ values, errors = {}, onChange }) {
  const update = (field) => (e) => {
    const val = e.target.type === 'checkbox' ? e.target.checked : e.target.value;
    onChange(field, val);
  };

  return (
    <fieldset className="bg-bf-surface border border-bf-border rounded p-4 space-y-4">
      <legend className="text-sm font-semibold text-bf-text px-1">Bond Details</legend>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <Field id="bond-isin" label="ISIN" required error={errors.isin}>
          <input
            id="bond-isin"
            type="text"
            value={values.isin}
            onChange={update('isin')}
            placeholder="US912828ZT04"
            className={`${INPUT_CLASS} uppercase`}
          />
        </Field>

        <Field id="bond-currency" label="Currency" error={errors.currency}>
          <input
            id="bond-currency"
            type="text"
            value={values.currency}
            onChange={update('currency')}
            placeholder="USD"
            maxLength={3}
            className={`${INPUT_CLASS} uppercase`}
          />
        </Field>

        <Field id="bond-face-value" label="Face Value" required error={errors.faceValue}>
          <input
            id="bond-face-value"
            type="text"
            inputMode="decimal"
            value={values.faceValue}
            onChange={update('faceValue')}
            placeholder="1000"
            className={`${INPUT_CLASS} tabular-nums`}
          />
        </Field>

        <Field
          id="bond-coupon-rate"
          label="Coupon Rate (decimal)"
          required
          error={errors.couponRate}
        >
          <input
            id="bond-coupon-rate"
            type="text"
            inputMode="decimal"
            value={values.couponRate}
            onChange={update('couponRate')}
            placeholder="0.06"
            className={`${INPUT_CLASS} tabular-nums`}
          />
        </Field>

        <Field id="bond-issue-date" label="Issue Date" required error={errors.issueDate}>
          <input
            id="bond-issue-date"
            type="date"
            value={values.issueDate}
            onChange={update('issueDate')}
            className={INPUT_CLASS}
          />
        </Field>

        <Field id="bond-maturity-date" label="Maturity Date" required error={errors.maturityDate}>
          <input
            id="bond-maturity-date"
            type="date"
            value={values.maturityDate}
            onChange={update('maturityDate')}
            className={INPUT_CLASS}
          />
        </Field>

        <Field
          id="bond-coupon-frequency"
          label="Coupon Frequency"
          required
          error={errors.couponFrequency}
        >
          <select
            id="bond-coupon-frequency"
            value={values.couponFrequency}
            onChange={update('couponFrequency')}
            className={INPUT_CLASS}
          >
            {COUPON_FREQUENCIES.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </Field>

        <Field
          id="bond-day-count"
          label="Day Count Convention"
          required
          error={errors.dayCountConvention}
        >
          <select
            id="bond-day-count"
            value={values.dayCountConvention}
            onChange={update('dayCountConvention')}
            className={INPUT_CLASS}
          >
            {DAY_COUNT_CONVENTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </Field>

        <Field
          id="bond-first-coupon"
          label="First Coupon Date (optional)"
          error={errors.firstCouponDate}
        >
          <input
            id="bond-first-coupon"
            type="date"
            value={values.firstCouponDate}
            onChange={update('firstCouponDate')}
            className={INPUT_CLASS}
          />
        </Field>

        <Field
          id="bond-penultimate-coupon"
          label="Penultimate Coupon Date (optional)"
          error={errors.penultimateCouponDate}
        >
          <input
            id="bond-penultimate-coupon"
            type="date"
            value={values.penultimateCouponDate}
            onChange={update('penultimateCouponDate')}
            className={INPUT_CLASS}
          />
        </Field>

        <Field
          id="bond-business-day"
          label="Business Day Convention"
          error={errors.businessDayConvention}
        >
          <select
            id="bond-business-day"
            value={values.businessDayConvention}
            onChange={update('businessDayConvention')}
            className={INPUT_CLASS}
          >
            {BUSINESS_DAY_CONVENTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </Field>

        <div className="flex items-end pb-1.5">
          <label
            htmlFor="bond-end-of-month"
            className="inline-flex items-center gap-2 text-xs font-medium text-bf-text cursor-pointer"
          >
            <input
              id="bond-end-of-month"
              type="checkbox"
              checked={Boolean(values.endOfMonth)}
              onChange={update('endOfMonth')}
              className="h-4 w-4 rounded border-bf-border text-bf-accent focus:ring-bf-accent"
            />
            End-of-month schedule rule
          </label>
        </div>
      </div>
    </fieldset>
  );
}
