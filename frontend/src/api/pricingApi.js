import { apiPost } from './client';

export function priceBond(payload, options = {}) {
  return apiPost('/v1/pricing/price', payload, options);
}

export function calculateYield(payload, options = {}) {
  return apiPost('/v1/pricing/yield', payload, options);
}

export function calculateRisk(payload, options = {}) {
  return apiPost('/v1/pricing/risk', payload, options);
}
