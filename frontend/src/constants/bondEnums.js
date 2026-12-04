export const COUPON_FREQUENCIES = [
  { value: 'ANNUAL', label: 'Annual (1/yr)' },
  { value: 'SEMI_ANNUAL', label: 'Semi-Annual (2/yr)' },
  { value: 'QUARTERLY', label: 'Quarterly (4/yr)' },
  { value: 'MONTHLY', label: 'Monthly (12/yr)' },
  { value: 'ZERO_COUPON', label: 'Zero Coupon' },
];

export const DAY_COUNT_CONVENTIONS = [
  { value: 'ACT_ACT_ICMA', label: 'ACT/ACT ICMA' },
  { value: 'ACT_ACT_ISDA', label: 'ACT/ACT ISDA' },
  { value: 'ACT_360', label: 'ACT/360' },
  { value: 'ACT_365_FIXED', label: 'ACT/365 Fixed' },
  { value: 'THIRTY_360_US', label: '30/360 US' },
  { value: 'THIRTY_E_360', label: '30E/360' },
];

export const BUSINESS_DAY_CONVENTIONS = [
  { value: 'UNADJUSTED', label: 'Unadjusted' },
  { value: 'FOLLOWING', label: 'Following' },
  { value: 'MODIFIED_FOLLOWING', label: 'Modified Following' },
  { value: 'PRECEDING', label: 'Preceding' },
];

export const COMPOUNDING_CONVENTIONS = [
  { value: 'PERIODIC', label: 'Periodic' },
  { value: 'ANNUAL', label: 'Annual' },
  { value: 'CONTINUOUS', label: 'Continuous' },
];

export const SCHEDULE_DIRECTIONS = [
  { value: 'BACKWARD', label: 'Backward (from maturity)' },
  { value: 'FORWARD', label: 'Forward (from issue)' },
];

export const PRICE_TYPES = [
  { value: 'CLEAN', label: 'Clean Price' },
  { value: 'DIRTY', label: 'Dirty Price' },
];
