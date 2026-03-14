const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || window.__API_BASE_URL__ || 'http://localhost:8080';

async function request(path, options = {}) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
    ...options,
  });

  const hasBody = response.status !== 204;
  const payload = hasBody ? await response.json().catch(() => null) : null;
  if (!response.ok) {
    throw new Error(payload?.message || '요청 처리에 실패했습니다.');
  }
  return payload;
}

export function getAvailableOrders() {
  return request('/api/payments/available-orders');
}

export function startPayment(input) {
  return request('/api/payments/start', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

export function confirmPayment(input) {
  return request('/api/payments/confirm', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

export function recordPaymentFailure(input) {
  return request('/api/payments/fail', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

export function getPaymentStatus(orderId) {
  return request(`/api/payments/${encodeURIComponent(orderId)}`);
}
