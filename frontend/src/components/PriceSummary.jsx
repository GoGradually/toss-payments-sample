export function PriceSummary({ order }) {
  const payableAmount = order?.amount ?? 0;

  return (
    <div className="summary-card">
      <div className="summary-row">
        <span>주문 금액</span>
        <strong>{formatWon(payableAmount)}</strong>
      </div>
      <div className="summary-row total">
        <span>최종 결제 금액</span>
        <strong>{formatWon(payableAmount)}</strong>
      </div>
    </div>
  );
}

function formatWon(amount) {
  return new Intl.NumberFormat('ko-KR').format(amount) + '원';
}
