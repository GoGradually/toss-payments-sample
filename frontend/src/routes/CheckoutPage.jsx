import { useEffect, useMemo, useRef, useState } from 'react';
import { getAvailableOrders, getPaymentStatus, startPayment } from '../api';
import { PageShell } from '../components/PageShell';
import { PriceSummary } from '../components/PriceSummary';

export function CheckoutPage() {
  const [availableOrders, setAvailableOrders] = useState([]);
  const [selectedOrderId, setSelectedOrderId] = useState('');
  const [paymentStart, setPaymentStart] = useState(null);
  const [status, setStatus] = useState('결제 가능한 주문을 불러오는 중입니다.');
  const [isStartingPayment, setIsStartingPayment] = useState(false);
  const [isRequestingPayment, setIsRequestingPayment] = useState(false);
  const widgetsRef = useRef(null);

  useEffect(() => {
    let active = true;
    getAvailableOrders()
      .then((payload) => {
        if (!active) return;
        setAvailableOrders(payload);
        setSelectedOrderId(payload[0]?.orderId || '');
        setStatus('결제 가능한 주문을 선택해 주세요.');
      })
      .catch((error) => {
        if (!active) return;
        setStatus(error.message);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!paymentStart) {
      return;
    }

    let active = true;
    const paymentMethod = document.getElementById('payment-method');
    const agreement = document.getElementById('agreement');
    if (paymentMethod) paymentMethod.innerHTML = '';
    if (agreement) agreement.innerHTML = '';

    async function mountWidget() {
      if (!window.TossPayments) {
        setStatus('토스 결제위젯 스크립트를 찾지 못했습니다.');
        return;
      }
      const tossPayments = window.TossPayments(paymentStart.clientKey);
      const widgets = tossPayments.widgets({ customerKey: paymentStart.customerKey });
      widgets.setAmount({ currency: 'KRW', value: paymentStart.amount });
      await widgets.renderPaymentMethods({ selector: '#payment-method', variantKey: 'DEFAULT' });
      await widgets.renderAgreement({ selector: '#agreement', variantKey: 'AGREEMENT' });
      if (active) {
        widgetsRef.current = widgets;
        setStatus('결제 세션이 준비되었습니다. 결제수단을 고른 뒤 진행하세요.');
      }
    }

    mountWidget().catch((error) => {
      if (!active) return;
      setStatus(error.message || '결제위젯을 초기화하지 못했습니다.');
    });

    return () => {
      active = false;
      widgetsRef.current = null;
    };
  }, [paymentStart]);

  const selectedOrder = useMemo(
    () => availableOrders.find((candidate) => candidate.orderId === selectedOrderId) ?? null,
    [availableOrders, selectedOrderId],
  );

  const canStartPayment = Boolean(selectedOrder && !isStartingPayment);
  const canRequestPayment = Boolean(paymentStart && widgetsRef.current && !isRequestingPayment);

  async function handleStartPayment() {
    if (!selectedOrderId) {
      setStatus('결제할 주문을 선택해 주세요.');
      return;
    }

    setIsStartingPayment(true);
    setStatus('결제 세션을 만드는 중입니다.');
    try {
      const payload = await startPayment({ orderId: selectedOrderId });
      setPaymentStart(payload);
    } catch (error) {
      setStatus(error.message);
    } finally {
      setIsStartingPayment(false);
    }
  }

  async function handleRequestPayment() {
    if (!widgetsRef.current || !paymentStart) {
      setStatus('먼저 결제 세션을 시작해 주세요.');
      return;
    }

    setIsRequestingPayment(true);
    setStatus('토스 결제창을 여는 중입니다.');
    try {
      await widgetsRef.current.requestPayment({
        orderId: paymentStart.orderId,
        orderName: paymentStart.orderName,
        successUrl: paymentStart.successUrl,
        failUrl: paymentStart.failUrl,
        customerName: paymentStart.customerName || '비회원',
      });
    } catch (error) {
      setStatus(error.message || '결제 요청을 시작하지 못했습니다.');
      setIsRequestingPayment(false);
    }
  }

  async function handleRefreshStatus() {
    if (!paymentStart?.orderId) {
      setStatus('조회할 결제 세션이 없습니다.');
      return;
    }
    try {
      const payload = await getPaymentStatus(paymentStart.orderId);
      setStatus(`결제 상태 ${payload.paymentStatus}`);
    } catch (error) {
      setStatus(error.message);
    }
  }

  return (
    <PageShell
      eyebrow="Toss Payments / Payment Module"
      title="토스 페이먼츠 결제 모듈."
      description="주문 모듈이 확정한 주문 스냅샷을 받아 payment session을 만들고, 토스 결제위젯으로 승인 처리합니다."
    >
      <section className="checkout-grid">
        <article className="panel-card">
          <div className="panel-tag">1. 결제할 주문 선택</div>
          <h2>주문 스냅샷</h2>
          <div className="catalog-grid">
            {availableOrders.map((item) => (
              <button
                key={item.orderId}
                type="button"
                className={`catalog-item ${selectedOrderId === item.orderId ? 'active' : ''}`}
                onClick={() => setSelectedOrderId(item.orderId)}
              >
                <strong>{item.orderName}</strong>
                <span>{item.orderId}</span>
                <span>{item.customerName || '비회원 주문'}</span>
                <span>{formatWon(item.amount)}</span>
              </button>
            ))}
          </div>
          <div className="hint-box">
            <span>선택된 주문</span>
            <strong>{selectedOrder?.orderId || '없음'}</strong>
          </div>
          <button type="button" className="primary-button" disabled={!canStartPayment} onClick={handleStartPayment}>
            {isStartingPayment ? '결제 준비 중...' : '결제 세션 시작'}
          </button>
          <p className="status-line">{status}</p>
        </article>

        <article className="panel-card">
          <div className="panel-tag">2. 결제위젯과 승인</div>
          <h2>{paymentStart?.orderName || selectedOrder?.orderName || '선택된 주문 없음'}</h2>
          <PriceSummary order={paymentStart || selectedOrder} />
          <div className="inline-meta">
            <span>주문번호</span>
            <strong>{paymentStart?.orderId || '아직 없음'}</strong>
          </div>
          <div id="payment-method" className="widget-slot" />
          <div id="agreement" className="widget-slot" />
          <div className="button-row">
            <button type="button" className="primary-button" disabled={!canRequestPayment} onClick={handleRequestPayment}>
              {isRequestingPayment ? '결제창 여는 중...' : '결제하기'}
            </button>
            <button type="button" className="secondary-button" onClick={handleRefreshStatus}>
              결제 상태 조회
            </button>
          </div>
        </article>
      </section>
    </PageShell>
  );
}

function formatWon(amount) {
  return new Intl.NumberFormat('ko-KR').format(amount) + '원';
}
