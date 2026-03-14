package me.gogradually.tosspaymentssample.payment.domain

import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException
import java.nio.charset.StandardCharsets
import java.time.OffsetDateTime
import java.security.MessageDigest
import java.util.Base64

data class PaymentOrderSnapshot(
    val orderId: String,
    val orderName: String,
    val customerId: String,
    val customerName: String?,
    val payableAmount: Money,
    val paymentAllowed: Boolean,
)

@JvmInline
value class CustomerKey private constructor(val value: String) {
    companion object {
        private const val MIN_LENGTH = 2
        private const val MAX_LENGTH = 50
        private val allowedPattern = Regex("^[A-Za-z0-9._=@-]{2,50}$")

        fun fromCustomerId(customerId: String): CustomerKey {
            if (customerId.isBlank()) {
                throw PaymentValidationException("고객 식별자는 비어 있을 수 없습니다.")
            }

            val encodedHash = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                    MessageDigest.getInstance("SHA-256").digest(customerId.toByteArray(StandardCharsets.UTF_8)),
                )
            return of("cust.$encodedHash")
        }

        fun of(value: String): CustomerKey {
            if (value.length !in MIN_LENGTH..MAX_LENGTH) {
                throw PaymentValidationException("고객키는 2자 이상 50자 이하여야 합니다.")
            }
            if (!allowedPattern.matches(value)) {
                throw PaymentValidationException("고객키는 영문 대소문자, 숫자, 특수문자 -, _, =, ., @만 사용할 수 있습니다.")
            }
            return CustomerKey(value)
        }
    }
}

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
    val customerId: String,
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
                customerId = snapshot.customerId,
                customerName = snapshot.customerName,
                paymentAmount = snapshot.payableAmount,
                status = PaymentSessionStatus.READY,
                updatedAt = createdAt,
            )
        }

        fun ready(
            orderId: String,
            orderName: String,
            customerId: String,
            customerName: String?,
            paymentAmount: Money,
            createdAt: OffsetDateTime,
        ): PaymentSession =
            PaymentSession(
                orderId = orderId,
                orderName = orderName,
                customerId = customerId,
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
