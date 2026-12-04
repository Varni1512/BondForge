/**
 * String-based decimal formatting utilities that never convert financial values
 * to IEEE-754 floating-point numbers.
 */

function splitDecimalString(raw) {
  if (raw === null || raw === undefined) {
    return null;
  }
  const str = String(raw).trim();
  if (!str) {
    return null;
  }
  const match = str.match(/^([+-])?(\d+)(?:\.(\d+))?$/);
  if (!match) {
    return null;
  }
  const sign = match[1] === '-' ? '-' : '';
  const intPart = match[2].replace(/^0+(?=\d)/, '');
  const fracPart = match[3] || '';
  return { sign, intPart, fracPart, raw: str };
}

function addGrouping(intPart) {
  return intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ',');
}

export function formatDecimal(value, displayDecimals = 6) {
  const parts = splitDecimalString(value);
  if (!parts) {
    return value === null || value === undefined || value === '' ? '—' : String(value);
  }
  const { sign, intPart, fracPart } = parts;
  const isZero = /^0+$/.test(intPart) && /^0*$/.test(fracPart);
  const effectiveSign = isZero ? '' : sign;

  if (displayDecimals <= 0) {
    return `${effectiveSign}${addGrouping(intPart)}`;
  }

  const paddedFrac = fracPart.padEnd(displayDecimals, '0');
  const slicedFrac = paddedFrac.slice(0, displayDecimals);
  return `${effectiveSign}${addGrouping(intPart)}.${slicedFrac}`;
}

export function formatCurrencyAmount(value, currency = 'USD', displayDecimals = 4) {
  const formatted = formatDecimal(value, displayDecimals);
  if (formatted === '—') {
    return formatted;
  }
  return currency ? `${currency} ${formatted}` : formatted;
}

/**
 * Shifts the decimal point 2 places to the right using pure string manipulation
 * so e.g. "0.0525" -> "5.2500%" without IEEE-754 rounding errors.
 */
export function formatPercent(value, displayDecimals = 4) {
  const parts = splitDecimalString(value);
  if (!parts) {
    return value === null || value === undefined || value === '' ? '—' : String(value);
  }
  const { sign, intPart, fracPart } = parts;
  const shiftedFracPadded = fracPart.padEnd(2, '0');
  const newInt = (intPart + shiftedFracPadded.slice(0, 2)).replace(/^0+(?=\d)/, '');
  const newFrac = shiftedFracPadded.slice(2);
  const shiftedStr = newFrac ? `${sign}${newInt}.${newFrac}` : `${sign}${newInt}`;
  return `${formatDecimal(shiftedStr, displayDecimals)}%`;
}

export function rawDecimalTitle(value) {
  if (value === null || value === undefined || value === '') {
    return undefined;
  }
  return `Exact value: ${String(value)}`;
}

export function formatTimestamp(isoString) {
  if (!isoString) {
    return '—';
  }
  const dt = new Date(isoString);
  if (Number.isNaN(dt.getTime())) {
    return String(isoString);
  }
  return dt.toISOString().replace('T', ' ').slice(0, 19) + ' UTC';
}
