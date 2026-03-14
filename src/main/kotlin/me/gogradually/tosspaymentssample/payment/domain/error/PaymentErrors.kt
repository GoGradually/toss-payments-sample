package me.gogradually.tosspaymentssample.payment.domain.error

open class PaymentModuleException(message: String) : RuntimeException(message)

class PayableOrderNotFoundException(orderId: String) :
    PaymentModuleException("결제 가능한 주문을 찾을 수 없습니다: $orderId")

class PaymentSessionNotFoundException(orderId: String) :
    PaymentModuleException("결제 세션을 찾을 수 없습니다: $orderId")

class PaymentValidationException(message: String) : PaymentModuleException(message)

class ExternalPaymentConfirmationException(
    val code: String,
    override val message: String,
) : PaymentModuleException(message)
