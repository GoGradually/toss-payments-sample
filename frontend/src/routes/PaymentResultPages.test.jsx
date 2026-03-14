import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PaymentSuccessPage } from './PaymentSuccessPage';
import { PaymentFailPage } from './PaymentFailPage';

describe('Payment result pages', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('renders confirmation result from api', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        mockJson({
          orderId: 'order-1',
          orderName: 'Payments Handbook',
          amount: 33000,
          paymentStatus: 'CONFIRMED',
          method: '카드',
          approvedAt: '2026-03-13T12:30:00Z',
        }),
      ),
    );

    render(
      <MemoryRouter
        initialEntries={['/success?paymentKey=pay&orderId=order-1&amount=33000']}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <Routes>
          <Route path="/success" element={<PaymentSuccessPage />} />
        </Routes>
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByText('결제가 완료되었습니다.')).toBeInTheDocument();
      expect(screen.getByText('Payments Handbook')).toBeInTheDocument();
    });
  });

  it('renders failure result from api', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        mockJson({
          orderId: 'order-1',
          paymentStatus: 'FAILED',
          failure: { code: 'USER_CANCEL', message: '사용자 취소' },
        }),
      ),
    );

    render(
      <MemoryRouter
        initialEntries={['/fail?orderId=order-1&code=USER_CANCEL&message=사용자%20취소']}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <Routes>
          <Route path="/fail" element={<PaymentFailPage />} />
        </Routes>
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByText('결제를 완료하지 못했습니다.')).toBeInTheDocument();
      expect(screen.getByText('USER_CANCEL')).toBeInTheDocument();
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
