package me.gogradually.tosspaymentssample.payment.domain

import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException
import java.time.OffsetDateTime

data class PaymentOrderSnapshot(
    val orderId: String,
    val orderName: String,
    val customerName: String?,
    val payableAmount: Money,
    val paymentAllowed: Boolean,
)

data class PaymentSuccessCallback(
    val paymentKey: String,
    val orderId: String,
    val amount: Money,
)

data class PaymentFailure(
    val code: String,
    val message: String,
)

data class PaymentConfirmation(
    val paymentKey: String,
    val orderId: String,
    val totalAmount: Money,
    val method: String?,
    val approvedAt: OffsetDateTime,
    val rawStatus: String,
)

data class PaymentSession(
    val orderId: String,
    val orderName: String,
    val customerName: String?,
    val paymentAmount: Money,
    val status: PaymentSessionStatus,
    val paymentKey: String? = null,
    val approvedAmount: Money? = null,
    val method: String? = null,
    val approvedAt: OffsetDateTime? = null,
    val failure: PaymentFailure? = null,
    val updatedAt: OffsetDateTime,
) {
    fun validateSuccessCallback(callback: PaymentSuccessCallback) {
        if (orderId != callback.orderId) {
            throw PaymentValidationException("성공 콜백의 주문번호가 결제 세션과 일치하지 않습니다.")
        }
        if (status != PaymentSessionStatus.READY) {
            throw PaymentValidationException("결제 세션이 승인 가능한 상태가 아닙니다.")
        }
        if (paymentAmount != callback.amount) {
            throw PaymentValidationException("성공 콜백의 금액이 결제 세션 금액과 일치하지 않습니다.")
        }
    }

    fun confirm(confirmation: PaymentConfirmation): PaymentSession {
        if (status != PaymentSessionStatus.READY) {
            throw PaymentValidationException("이미 처리된 결제 세션입니다.")
        }
        if (orderId != confirmation.orderId) {
            throw PaymentValidationException("승인 응답의 주문번호가 결제 세션과 일치하지 않습니다.")
        }
        if (paymentAmount != confirmation.totalAmount) {
            throw PaymentValidationException("승인 응답의 금액이 주문 금액과 일치하지 않습니다.")
        }
        return copy(
            status = PaymentSessionStatus.CONFIRMED,
            paymentKey = confirmation.paymentKey,
            approvedAmount = confirmation.totalAmount,
            method = confirmation.method,
            approvedAt = confirmation.approvedAt,
            failure = null,
            updatedAt = confirmation.approvedAt,
        )
    }

    fun fail(code: String, message: String, updatedAt: OffsetDateTime): PaymentSession =
        copy(
            status = PaymentSessionStatus.FAILED,
            failure = PaymentFailure(code = code, message = message),
            updatedAt = updatedAt,
        )

    companion object {
        fun start(snapshot: PaymentOrderSnapshot, createdAt: OffsetDateTime): PaymentSession {
            if (!snapshot.paymentAllowed) {
                throw PaymentValidationException("현재 주문은 결제를 시작할 수 없습니다.")
            }
            return PaymentSession(
                orderId = snapshot.orderId,
                orderName = snapshot.orderName,
                customerName = snapshot.customerName,
                paymentAmount = snapshot.payableAmount,
                status = PaymentSessionStatus.READY,
                updatedAt = createdAt,
            )
        }

        fun ready(orderId: String, orderName: String, customerName: String?, paymentAmount: Money, createdAt: OffsetDateTime): PaymentSession =
            PaymentSession(
                orderId = orderId,
                orderName = orderName,
                customerName = customerName,
                paymentAmount = paymentAmount,
                status = PaymentSessionStatus.READY,
                updatedAt = createdAt,
            )
    }
}

enum class PaymentSessionStatus {
    READY,
    CONFIRMED,
    FAILED,
}
