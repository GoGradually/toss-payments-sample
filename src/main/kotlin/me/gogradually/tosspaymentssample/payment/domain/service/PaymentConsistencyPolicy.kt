package me.gogradually.tosspaymentssample.payment.domain.service

import me.gogradually.tosspaymentssample.payment.domain.PaymentOrderSnapshot
import me.gogradually.tosspaymentssample.payment.domain.PaymentSession
import me.gogradually.tosspaymentssample.payment.domain.PaymentSuccessCallback
import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException

class PaymentConsistencyPolicy {
    fun validateBeforeConfirmation(
        orderSnapshot: PaymentOrderSnapshot,
        paymentSession: PaymentSession,
        callback: PaymentSuccessCallback,
    ) {
        if (!orderSnapshot.paymentAllowed) {
            throw PaymentValidationException("현재 주문은 결제할 수 없습니다.")
        }
        if (orderSnapshot.orderId != paymentSession.orderId) {
            throw PaymentValidationException("주문 스냅샷과 결제 세션의 주문번호가 일치하지 않습니다.")
        }
        if (paymentSession.paymentAmount != orderSnapshot.payableAmount) {
            throw PaymentValidationException("주문 스냅샷 금액과 결제 세션 금액이 일치하지 않습니다.")
        }
        paymentSession.validateSuccessCallback(callback)
        if (orderSnapshot.orderId != callback.orderId) {
            throw PaymentValidationException("성공 콜백의 주문번호가 주문 스냅샷과 일치하지 않습니다.")
        }
        if (orderSnapshot.payableAmount != callback.amount) {
            throw PaymentValidationException("성공 콜백의 금액이 주문 스냅샷과 일치하지 않습니다.")
        }
    }
}
