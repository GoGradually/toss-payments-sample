import { Navigate, Route, Routes } from 'react-router-dom';
import { CheckoutPage } from './routes/CheckoutPage';
import { PaymentSuccessPage } from './routes/PaymentSuccessPage';
import { PaymentFailPage } from './routes/PaymentFailPage';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<CheckoutPage />} />
      <Route path="/success" element={<PaymentSuccessPage />} />
      <Route path="/fail" element={<PaymentFailPage />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

