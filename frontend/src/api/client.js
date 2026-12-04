export function resolveApiBase(rawBase = import.meta.env?.VITE_API_BASE_URL) {
  const trimmed = typeof rawBase === 'string' ? rawBase.trim().replace(/\/+$/, '') : '';
  if (!trimmed) {
    return '/api';
  }
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`;
}

export class ApiError extends Error {
  constructor(status, title, detail) {
    super(detail || title || `Request failed with status ${status}`);
    this.name = 'ApiError';
    this.status = status;
    this.title = title || 'Request Error';
    this.detail = detail || this.message;
  }
}

function buildUrl(path, query, apiBase = resolveApiBase()) {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  const relativePath = normalizedPath.startsWith('/api/')
    ? normalizedPath.slice(4)
    : normalizedPath;
  const fullPath = `${apiBase}${relativePath}`;

  if (!query) {
    return fullPath;
  }

  const params = new URLSearchParams();
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params.append(key, String(value));
    }
  });
  const qs = params.toString();
  return qs ? `${fullPath}?${qs}` : fullPath;
}

async function parseBodySafe(response) {
  const text = await response.text();
  if (!text) {
    return null;
  }
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

export async function apiRequest(path, options = {}) {
  const { method = 'GET', body, query, headers = {}, signal } = options;
  const url = buildUrl(path, query);

  const requestHeaders = {
    Accept: 'application/json, application/problem+json',
    ...headers,
  };

  let serializedBody;
  if (body !== undefined) {
    requestHeaders['Content-Type'] = 'application/json';
    serializedBody = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(url, {
      method,
      headers: requestHeaders,
      body: serializedBody,
      signal,
    });
  } catch (err) {
    throw new ApiError(
      0,
      'Network Error',
      err?.message && err.message !== 'Failed to fetch'
        ? `Unable to reach the BondForge API: ${err.message}`
        : 'Unable to reach the BondForge API. Verify the backend service is running.'
    );
  }

  const payload = await parseBodySafe(response);

  if (!response.ok) {
    if (payload && typeof payload === 'object') {
      throw new ApiError(
        payload.status ?? response.status,
        payload.title || response.statusText || 'Request Error',
        payload.detail || payload.message || `HTTP ${response.status}`
      );
    }
    throw new ApiError(
      response.status,
      response.statusText || 'Request Error',
      typeof payload === 'string' && payload.trim()
        ? payload
        : `Request failed with HTTP ${response.status}`
    );
  }

  return payload;
}

export function apiGet(path, query, options = {}) {
  return apiRequest(path, { ...options, method: 'GET', query });
}

export function apiPost(path, body, options = {}) {
  return apiRequest(path, { ...options, method: 'POST', body });
}
