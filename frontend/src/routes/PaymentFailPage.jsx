import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { recordPaymentFailure } from '../api';
import { PageShell } from '../components/PageShell';

export function PaymentFailPage() {
  const [searchParams] = useSearchParams();
  const [state, setState] = useState({ loading: true, result: null, error: null });

  useEffect(() => {
    recordPaymentFailure({
      orderId: searchParams.get('orderId'),
      code: searchParams.get('code'),
      message: searchParams.get('message'),
    })
      .then((result) => setState({ loading: false, result, error: null }))
      .catch((error) => setState({ loading: false, result: null, error: error.message }));
  }, [searchParams]);

  return (
    <PageShell
      eyebrow="Payment Result"
      title="결제 실패 또는 취소"
      description="실패 리다이렉트도 React가 직접 받고, 백엔드에 실패 원인을 기록합니다."
      backToHome
    >
      <section className="result-card error-tone">
        {state.loading ? <p>실패 정보를 정리하는 중입니다.</p> : null}
        {state.error ? <p>{state.error}</p> : null}
        {state.result ? (
          <>
            <h2>결제를 완료하지 못했습니다.</h2>
            <dl className="result-grid">
              <ResultRow label="주문번호" value={state.result.orderId || '없음'} />
              <ResultRow label="결제 상태" value={state.result.paymentStatus || '미정'} />
              <ResultRow label="오류 코드" value={state.result.failure?.code || '미상'} />
              <ResultRow label="오류 메시지" value={state.result.failure?.message || '실패 정보 없음'} />
            </dl>
          </>
        ) : null}
        <Link className="back-link" to="/">
          체크아웃으로 돌아가기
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
