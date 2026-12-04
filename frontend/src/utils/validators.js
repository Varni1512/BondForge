const ISIN_REGEX = /^[A-Z]{2}[A-Z0-9]{9}[0-9]$/;
const CURRENCY_REGEX = /^[A-Z]{3}$/;
const DATE_REGEX = /^\d{4}-\d{2}-\d{2}$/;
const DECIMAL_REGEX = /^[+-]?(?:\d+\.?\d*|\.\d+)$/;
const POSITIVE_INT_REGEX = /^[1-9]\d*$/;

export function isValidDecimalString(value) {
  return typeof value === 'string' && DECIMAL_REGEX.test(value.trim());
}

export function isStrictlyPositiveDecimal(value) {
  if (!isValidDecimalString(value)) {
    return false;
  }
  const trimmed = value.trim();
  if (trimmed.startsWith('-')) {
    return false;
  }
  return /[1-9]/.test(trimmed);
}

export function isValidIsoDate(value) {
  if (typeof value !== 'string' || !DATE_REGEX.test(value)) {
    return false;
  }
  const [y, m, d] = value.split('-').map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d));
  return (
    dt.getUTCFullYear() === y &&
    dt.getUTCMonth() === m - 1 &&
    dt.getUTCDate() === d
  );
}

export function parseHolidaysInput(rawHolidays) {
  if (!rawHolidays || !rawHolidays.trim()) {
    return { holidays: [], error: null };
  }
  const tokens = rawHolidays
    .split(/[\s,;]+/)
    .map((t) => t.trim())
    .filter(Boolean);

  for (const token of tokens) {
    if (!isValidIsoDate(token)) {
      return {
        holidays: [],
        error: `Invalid holiday date "${token}". Use YYYY-MM-DD format.`,
      };
    }
  }
  return { holidays: tokens, error: null };
}

export function validateBondTermSheet(bond) {
  const errors = {};

  const isin = (bond.isin || '').trim().toUpperCase();
  if (!isin) {
    errors.isin = 'ISIN is required.';
  } else if (!ISIN_REGEX.test(isin)) {
    errors.isin = 'ISIN must be 12 characters (e.g. US912828ZT04).';
  }

  if (!bond.faceValue || !String(bond.faceValue).trim()) {
    errors.faceValue = 'Face value is required.';
  } else if (!isStrictlyPositiveDecimal(String(bond.faceValue))) {
    errors.faceValue = 'Face value must be a strictly positive decimal.';
  }

  if (bond.couponRate === '' || bond.couponRate === null || bond.couponRate === undefined) {
    errors.couponRate = 'Coupon rate is required (e.g. 0.06 for 6%).';
  } else if (!isValidDecimalString(String(bond.couponRate))) {
    errors.couponRate = 'Coupon rate must be a valid decimal.';
  }

  if (!bond.issueDate) {
    errors.issueDate = 'Issue date is required.';
  } else if (!isValidIsoDate(bond.issueDate)) {
    errors.issueDate = 'Issue date must be YYYY-MM-DD.';
  }

  if (!bond.maturityDate) {
    errors.maturityDate = 'Maturity date is required.';
  } else if (!isValidIsoDate(bond.maturityDate)) {
    errors.maturityDate = 'Maturity date must be YYYY-MM-DD.';
  } else if (bond.issueDate && bond.maturityDate <= bond.issueDate) {
    errors.maturityDate = 'Maturity date must be after issue date.';
  }

  if (bond.firstCouponDate && !isValidIsoDate(bond.firstCouponDate)) {
    errors.firstCouponDate = 'First coupon date must be YYYY-MM-DD.';
  }

  if (bond.penultimateCouponDate && !isValidIsoDate(bond.penultimateCouponDate)) {
    errors.penultimateCouponDate = 'Penultimate coupon date must be YYYY-MM-DD.';
  }

  if (!bond.couponFrequency) {
    errors.couponFrequency = 'Coupon frequency is required.';
  }

  if (!bond.dayCountConvention) {
    errors.dayCountConvention = 'Day count convention is required.';
  }

  if (bond.currency && bond.currency.trim()) {
    const curr = bond.currency.trim().toUpperCase();
    if (!CURRENCY_REGEX.test(curr)) {
      errors.currency = 'Currency must be a 3-letter ISO code (e.g. USD).';
    }
  }

  return errors;
}

export function validateMarketInputs(market, bond, mode) {
  const errors = {};

  if (!market.settlementDate) {
    errors.settlementDate = 'Settlement date is required.';
  } else if (!isValidIsoDate(market.settlementDate)) {
    errors.settlementDate = 'Settlement date must be YYYY-MM-DD.';
  } else {
    if (bond.issueDate && market.settlementDate < bond.issueDate) {
      errors.settlementDate = 'Settlement date cannot precede issue date.';
    }
    if (bond.maturityDate && market.settlementDate >= bond.maturityDate) {
      errors.settlementDate = 'Settlement date must be strictly before maturity date.';
    }
  }

  if (mode === 'yield') {
    if (!market.targetPrice || !String(market.targetPrice).trim()) {
      errors.targetPrice = 'Target price is required.';
    } else if (!isStrictlyPositiveDecimal(String(market.targetPrice))) {
      errors.targetPrice = 'Target price must be strictly positive.';
    }
  } else {
    if (market.marketYield === '' || market.marketYield === null || market.marketYield === undefined) {
      errors.marketYield = 'Market yield is required (e.g. 0.05 for 5%).';
    } else if (!isValidDecimalString(String(market.marketYield))) {
      errors.marketYield = 'Market yield must be a valid decimal.';
    }
  }

  if (market.compoundingFrequency !== '' && market.compoundingFrequency !== null && market.compoundingFrequency !== undefined) {
    if (!POSITIVE_INT_REGEX.test(String(market.compoundingFrequency).trim())) {
      errors.compoundingFrequency = 'Compounding frequency must be a positive integer.';
    }
  }

  const holidayCheck = parseHolidaysInput(market.holidaysText || '');
  if (holidayCheck.error) {
    errors.holidaysText = holidayCheck.error;
  }

  return errors;
}

export function buildBondPayload(bond) {
  return {
    isin: bond.isin.trim().toUpperCase(),
    faceValue: bond.faceValue.trim(),
    couponRate: bond.couponRate.trim(),
    issueDate: bond.issueDate,
    maturityDate: bond.maturityDate,
    firstCouponDate: bond.firstCouponDate ? bond.firstCouponDate : null,
    penultimateCouponDate: bond.penultimateCouponDate ? bond.penultimateCouponDate : null,
    couponFrequency: bond.couponFrequency,
    dayCountConvention: bond.dayCountConvention,
    businessDayConvention: bond.businessDayConvention || 'UNADJUSTED',
    endOfMonth: Boolean(bond.endOfMonth),
    currency: bond.currency && bond.currency.trim() ? bond.currency.trim().toUpperCase() : 'USD',
  };
}

export function buildScheduleOptionsPayload(market) {
  const { holidays } = parseHolidaysInput(market.holidaysText || '');
  return {
    direction: market.scheduleDirection || 'BACKWARD',
    holidays,
  };
}

export function bondSummaryToFormValues(summary) {
  if (!summary) {
    return null;
  }
  return {
    isin: summary.isin || '',
    faceValue: summary.faceValue !== undefined && summary.faceValue !== null ? String(summary.faceValue) : '',
    couponRate: summary.couponRate !== undefined && summary.couponRate !== null ? String(summary.couponRate) : '',
    issueDate: summary.issueDate || '',
    maturityDate: summary.maturityDate || '',
    firstCouponDate: summary.firstCouponDate || '',
    penultimateCouponDate: summary.penultimateCouponDate || '',
    couponFrequency: summary.couponFrequency || 'SEMI_ANNUAL',
    dayCountConvention: summary.dayCountConvention || 'ACT_ACT_ICMA',
    businessDayConvention: summary.businessDayConvention || 'UNADJUSTED',
    endOfMonth: Boolean(summary.endOfMonth),
    currency: summary.currency || 'USD',
  };
}
