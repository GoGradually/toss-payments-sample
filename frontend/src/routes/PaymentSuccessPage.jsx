import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { confirmPayment } from '../api';
import { PageShell } from '../components/PageShell';

export function PaymentSuccessPage() {
  const [searchParams] = useSearchParams();
  const [state, setState] = useState({ loading: true, result: null, error: null });

  useEffect(() => {
    confirmPayment({
      paymentKey: searchParams.get('paymentKey'),
      orderId: searchParams.get('orderId'),
      amount: Number(searchParams.get('amount') || 0),
    })
      .then((result) => setState({ loading: false, result, error: null }))
      .catch((error) => setState({ loading: false, result: null, error: error.message }));
  }, [searchParams]);

  return (
    <PageShell
      eyebrow="Payment Result"
      title="결제 확인 결과"
      description="React 라우트가 success URL을 수신하고, 백엔드 확인 API를 호출해 최종 상태를 확정합니다."
      backToHome
    >
      <section className="result-card success-tone">
        {state.loading ? <p>승인 결과를 확인하는 중입니다.</p> : null}
        {state.error ? <p>{state.error}</p> : null}
        {state.result ? (
          <>
            <h2>결제가 완료되었습니다.</h2>
            <dl className="result-grid">
              <ResultRow label="주문번호" value={state.result.orderId} />
              <ResultRow label="주문명" value={state.result.orderName} />
              <ResultRow label="결제 금액" value={formatWon(state.result.amount)} />
              <ResultRow label="결제 수단" value={state.result.method || '미상'} />
              <ResultRow label="승인 시각" value={state.result.approvedAt} />
              <ResultRow label="결제 상태" value={state.result.paymentStatus} />
            </dl>
          </>
        ) : null}
        <Link className="back-link" to="/">
          다른 주문 결제하기
        </Link>
      </section>
    </PageShell>
  );
}

function ResultRow({ label, value }) {
  return (
    <>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </>
  );
}

function formatWon(amount) {
  return new Intl.NumberFormat('ko-KR').format(amount) + '원';
}
