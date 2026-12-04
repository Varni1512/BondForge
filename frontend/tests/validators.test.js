import { describe, expect, it } from 'vitest';
import {
  buildBondPayload,
  validateBondTermSheet,
  validateMarketInputs,
} from '../src/utils/validators';

describe('validators', () => {
  const validBond = {
    isin: 'us912828zt04',
    faceValue: '1000',
    couponRate: '0.06',
    issueDate: '2025-01-15',
    maturityDate: '2030-01-15',
    firstCouponDate: '',
    penultimateCouponDate: '',
    couponFrequency: 'SEMI_ANNUAL',
    dayCountConvention: 'ACT_ACT_ICMA',
    businessDayConvention: 'UNADJUSTED',
    endOfMonth: false,
    currency: 'usd',
  };

  it('validates a complete bond term sheet with zero errors', () => {
    expect(validateBondTermSheet(validBond)).toEqual({});
  });

  it('flags missing or invalid bond fields', () => {
    const errors = validateBondTermSheet({
      ...validBond,
      isin: 'BAD',
      faceValue: '-10',
      maturityDate: '2024-01-01',
      currency: 'US',
    });

    expect(errors.isin).toBeDefined();
    expect(errors.faceValue).toBeDefined();
    expect(errors.maturityDate).toBeDefined();
    expect(errors.currency).toBeDefined();
  });

  it('validates market inputs for pricing and yield modes', () => {
    const priceErrors = validateMarketInputs(
      {
        settlementDate: '2024-01-01',
        marketYield: 'abc',
        compoundingFrequency: '0',
        holidaysText: '2025-99-99',
      },
      validBond,
      'price'
    );
    expect(priceErrors.settlementDate).toBeDefined();
    expect(priceErrors.marketYield).toBeDefined();
    expect(priceErrors.compoundingFrequency).toBeDefined();
    expect(priceErrors.holidaysText).toBeDefined();

    const yieldErrors = validateMarketInputs(
      { settlementDate: '2025-04-15', targetPrice: '0', holidaysText: '' },
      validBond,
      'yield'
    );
    expect(yieldErrors.targetPrice).toBeDefined();
  });

  it('builds normalized BondTermSheetRequest payload without altering decimal strings', () => {
    const payload = buildBondPayload({
      ...validBond,
      faceValue: '1000.1234567890123456789',
    });

    expect(payload).toEqual({
      isin: 'US912828ZT04',
      faceValue: '1000.1234567890123456789',
      couponRate: '0.06',
      issueDate: '2025-01-15',
      maturityDate: '2030-01-15',
      firstCouponDate: null,
      penultimateCouponDate: null,
      couponFrequency: 'SEMI_ANNUAL',
      dayCountConvention: 'ACT_ACT_ICMA',
      businessDayConvention: 'UNADJUSTED',
      endOfMonth: false,
      currency: 'USD',
    });
  });
});
