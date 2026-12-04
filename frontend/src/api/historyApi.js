import { apiGet } from './client';

export function getPricingHistory(
  { isin = '', page = 0, size = 20, sortBy = 'createdAt', sortDir = 'DESC' } = {},
  options = {}
) {
  return apiGet('/v1/history/pricing', { isin, page, size, sortBy, sortDir }, options);
}

export function getYieldHistory(
  { isin = '', page = 0, size = 20, sortBy = 'createdAt', sortDir = 'DESC' } = {},
  options = {}
) {
  return apiGet('/v1/history/yields', { isin, page, size, sortBy, sortDir }, options);
}

export function getRiskHistory(
  { isin = '', page = 0, size = 20, sortBy = 'createdAt', sortDir = 'DESC' } = {},
  options = {}
) {
  return apiGet('/v1/history/risk', { isin, page, size, sortBy, sortDir }, options);
}
