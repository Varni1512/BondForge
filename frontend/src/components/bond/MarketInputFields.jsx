import {
  COMPOUNDING_CONVENTIONS,
  PRICE_TYPES,
  SCHEDULE_DIRECTIONS,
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

export function MarketInputFields({ mode = 'price', values, errors = {}, onChange }) {
  const update = (field) => (e) => {
    const val = e.target.type === 'checkbox' ? e.target.checked : e.target.value;
    onChange(field, val);
  };

  return (
    <fieldset className="bg-bf-surface border border-bf-border rounded p-4 space-y-4">
      <legend className="text-sm font-semibold text-bf-text px-1">
        Market &amp; Schedule Options
      </legend>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <Field
          id="market-settlement-date"
          label="Settlement Date"
          required
          error={errors.settlementDate}
        >
          <input
            id="market-settlement-date"
            type="date"
            value={values.settlementDate}
            onChange={update('settlementDate')}
            className={INPUT_CLASS}
          />
        </Field>

        {mode === 'yield' ? (
          <>
            <Field
              id="market-target-price"
              label="Target Price"
              required
              error={errors.targetPrice}
            >
              <input
                id="market-target-price"
                type="text"
                inputMode="decimal"
                value={values.targetPrice}
                onChange={update('targetPrice')}
                placeholder="1025.50"
                className={`${INPUT_CLASS} tabular-nums`}
              />
            </Field>

            <Field id="market-price-type" label="Price Type" error={errors.priceType}>
              <select
                id="market-price-type"
                value={values.priceType}
                onChange={update('priceType')}
                className={INPUT_CLASS}
              >
                {PRICE_TYPES.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </Field>
          </>
        ) : (
          <Field
            id="market-yield"
            label="Market Yield (decimal)"
            required
            error={errors.marketYield}
          >
            <input
              id="market-yield"
              type="text"
              inputMode="decimal"
              value={values.marketYield}
              onChange={update('marketYield')}
              placeholder="0.05"
              className={`${INPUT_CLASS} tabular-nums`}
            />
          </Field>
        )}

        <Field
          id="market-compounding-convention"
          label="Compounding Convention"
          error={errors.compoundingConvention}
        >
          <select
            id="market-compounding-convention"
            value={values.compoundingConvention}
            onChange={update('compoundingConvention')}
            className={INPUT_CLASS}
          >
            {COMPOUNDING_CONVENTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </Field>

        <Field
          id="market-compounding-frequency"
          label="Compounding Frequency (optional)"
          error={errors.compoundingFrequency}
        >
          <input
            id="market-compounding-frequency"
            type="text"
            inputMode="numeric"
            value={values.compoundingFrequency}
            onChange={update('compoundingFrequency')}
            placeholder="Default from coupon"
            className={`${INPUT_CLASS} tabular-nums`}
          />
        </Field>

        <Field
          id="market-schedule-direction"
          label="Schedule Direction"
          error={errors.scheduleDirection}
        >
          <select
            id="market-schedule-direction"
            value={values.scheduleDirection}
            onChange={update('scheduleDirection')}
            className={INPUT_CLASS}
          >
            {SCHEDULE_DIRECTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </select>
        </Field>
      </div>

      <Field
        id="market-holidays"
        label="Additional Holidays (optional, comma-separated YYYY-MM-DD)"
        error={errors.holidaysText}
      >
        <input
          id="market-holidays"
          type="text"
          value={values.holidaysText}
          onChange={update('holidaysText')}
          placeholder="2025-12-25, 2026-01-01"
          className={INPUT_CLASS}
        />
      </Field>

      <div className="pt-1">
        <label
          htmlFor="market-persist"
          className="inline-flex items-center gap-2 text-xs font-medium text-bf-text cursor-pointer"
        >
          <input
            id="market-persist"
            type="checkbox"
            checked={Boolean(values.persist)}
            onChange={update('persist')}
            className="h-4 w-4 rounded border-bf-border text-bf-accent focus:ring-bf-accent"
          />
          Persist calculation to history
        </label>
      </div>
    </fieldset>
  );
}
