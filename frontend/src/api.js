// Small fetch wrapper: base URL, JWT header, JSON handling and readable errors.
const BASE = import.meta.env.VITE_API_URL || '/api';

export const tokenStore = {
  get: () => localStorage.getItem('token'),
  set: (t) => localStorage.setItem('token', t),
  clear: () => localStorage.removeItem('token'),
};

async function request(path, { method = 'GET', body, params } = {}) {
  const query = new URLSearchParams();
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== '' && v !== null && v !== undefined) query.set(k, v);
  });
  const qs = query.toString();

  const headers = { 'Content-Type': 'application/json' };
  const token = tokenStore.get();
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(`${BASE}${path}${qs ? `?${qs}` : ''}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401 && token) {
    tokenStore.clear();
    window.dispatchEvent(new Event('auth-expired'));
  }
  if (res.status === 204) return null;

  let data = null;
  try {
    data = await res.json();
  } catch {
    /* empty body */
  }
  if (!res.ok) {
    const fields = data?.fieldErrors
      ? Object.entries(data.fieldErrors).map(([f, m]) => `${f}: ${m}`).join(', ')
      : '';
    throw new Error(fields || data?.message || `Request failed (${res.status})`);
  }
  return data;
}

export const api = {
  register: (b) => request('/auth/register', { method: 'POST', body: b }),
  login: (b) => request('/auth/login', { method: 'POST', body: b }),
  me: () => request('/users/me'),
  setGoal: (monthlySavingsGoal) =>
    request('/users/me/savings-goal', { method: 'PUT', body: { monthlySavingsGoal } }),

  categories: (type) => request('/categories', { params: { type } }),
  createCategory: (b) => request('/categories', { method: 'POST', body: b }),
  updateCategory: (id, b) => request(`/categories/${id}`, { method: 'PUT', body: b }),
  deleteCategory: (id) => request(`/categories/${id}`, { method: 'DELETE' }),

  transactions: (params) => request('/transactions', { params }),
  createTransaction: (b) => request('/transactions', { method: 'POST', body: b }),
  updateTransaction: (id, b) => request(`/transactions/${id}`, { method: 'PUT', body: b }),
  deleteTransaction: (id) => request(`/transactions/${id}`, { method: 'DELETE' }),

  summary: (month) => request('/reports/summary', { params: { month } }),
  trend: (year) => request('/reports/trend', { params: { year } }),
  categoryReport: (month, type = 'EXPENSE') => request('/reports/categories', { params: { month, type } }),
  insights: (month) => request('/reports/insights', { params: { month } }),
};
