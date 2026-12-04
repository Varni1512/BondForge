import { apiGet, apiPost } from './client';

export function createBond(payload, options = {}) {
  return apiPost('/v1/bonds', payload, options);
}

export function getBonds(
  { page = 0, size = 20, sortBy = 'createdAt', sortDir = 'DESC' } = {},
  options = {}
) {
  return apiGet('/v1/bonds', { page, size, sortBy, sortDir }, options);
}

export function getBondByIsin(isin, options = {}) {
  return apiGet(`/v1/bonds/${encodeURIComponent(isin)}`, undefined, options);
}
