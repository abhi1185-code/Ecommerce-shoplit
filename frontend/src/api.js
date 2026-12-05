// All calls go to /api/*, which Vite proxies to the API gateway on :8080.

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function request(path, options = {}) {
  let res;
  try {
    res = await fetch(path, {
      headers: { 'Content-Type': 'application/json' },
      ...options,
      body: options.body ? JSON.stringify(options.body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Is the API gateway running on :8080?');
  }

  if (res.status === 204) return null;
  const text = await res.text();
  const data = text ? safeJson(text) : null;

  if (!res.ok) {
    // Services answer errors as RFC 7807 ProblemDetail: { title, status, detail }.
    const message =
      data?.detail ||
      data?.title ||
      (res.status === 503 || res.status === 502
        ? 'A service is unavailable right now. Please try again shortly.'
        : `Request failed (${res.status})`);
    throw new ApiError(res.status, message);
  }
  return data;
}

function safeJson(text) {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

export const api = {
  products: () => request('/api/products'),
  inventory: () => request('/api/inventory'),

  placeOrder: (order) => request('/api/orders', { method: 'POST', body: order }),
  orders: () => request('/api/orders'),
  order: (id) => request(`/api/orders/${id}`),
  cancelOrder: (id) => request(`/api/orders/${id}/cancel`, { method: 'POST' }),

  paymentForOrder: (orderId) => request(`/api/payments/order/${orderId}`),
  pay: (paymentId, card) => request(`/api/payments/${paymentId}/pay`, { method: 'POST', body: card }),
};

const inr = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });
export const money = (n) => inr.format(Number(n ?? 0));
