import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { CheckoutPage } from './CheckoutPage';

describe('CheckoutPage', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('renders payable orders from backend', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValueOnce(mockJson([
        {
          orderId: 'order-book-1001',
          orderName: 'Payments Handbook',
          customerName: '홍길동',
          amount: 42000,
          paymentAllowed: true,
        },
      ])),
    );

    render(
      <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <CheckoutPage />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getAllByText('Payments Handbook').length).toBeGreaterThan(0);
      expect(screen.getByText('홍길동')).toBeInTheDocument();
      expect(screen.getAllByText('42,000원').length).toBeGreaterThan(0);
      expect(screen.getAllByText('order-book-1001').length).toBeGreaterThan(0);
    });
  });
});

function mockJson(payload) {
  return Promise.resolve({
    ok: true,
    status: 200,
    json: async () => payload,
  });
}
