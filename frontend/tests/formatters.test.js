import { describe, expect, it } from 'vitest';
import {
  formatCurrencyAmount,
  formatDecimal,
  formatPercent,
  rawDecimalTitle,
} from '../src/utils/formatters';

describe('formatters (string-based decimal precision)', () => {
  it('formats decimal strings with grouping and zero-padding without float rounding', () => {
    expect(formatDecimal('1042.6812345678901234567890123456', 4)).toBe('1,042.6812');
    expect(formatDecimal('1000', 2)).toBe('1,000.00');
    expect(formatDecimal('-0.0000', 4)).toBe('0.0000');
  });

  it('formats percentages via decimal-point shift without IEEE-754 artifacts', () => {
    expect(formatPercent('0.0525', 4)).toBe('5.2500%');
    expect(formatPercent('0.06', 2)).toBe('6.00%');
    expect(formatPercent('-0.015', 4)).toBe('-1.5000%');
  });

  it('formats currency amounts and preserves exact value in title', () => {
    const exact = '1042.6812345678901234567890123456';
    expect(formatCurrencyAmount(exact, 'USD', 4)).toBe('USD 1,042.6812');
    expect(rawDecimalTitle(exact)).toBe(`Exact value: ${exact}`);
  });
});
