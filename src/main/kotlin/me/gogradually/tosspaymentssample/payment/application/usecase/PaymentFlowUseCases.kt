package me.gogradually.tosspaymentssample.payment.application.usecase

import me.gogradually.tosspaymentssample.payment.application.port.CheckoutConfigurationPort
import me.gogradually.tosspaymentssample.payment.application.port.OrderPaymentSnapshotPort
import me.gogradually.tosspaymentssample.payment.application.port.TossPaymentPort
import me.gogradually.tosspaymentssample.payment.domain.CustomerKey
import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentOrderSnapshot
import me.gogradually.tosspaymentssample.payment.domain.PaymentSession
import me.gogradually.tosspaymentssample.payment.domain.PaymentSessionStatus
import me.gogradually.tosspaymentssample.payment.domain.PaymentSuccessCallback
import me.gogradually.tosspaymentssample.payment.domain.repository.PaymentSessionRepository
import me.gogradually.tosspaymentssample.payment.domain.error.ExternalPaymentConfirmationException
import me.gogradually.tosspaymentssample.payment.domain.error.PayableOrderNotFoundException
import me.gogradually.tosspaymentssample.payment.domain.error.PaymentSessionNotFoundException
import me.gogradually.tosspaymentssample.payment.domain.service.PaymentConsistencyPolicy
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.OffsetDateTime

data class PayableOrderSummary(
    val orderId: String,
    val orderName: String,
    val customerName: String?,
    val amount: Long,
    val paymentAllowed: Boolean,
)

data class StartPaymentCommand(
    val orderId: String,
)

data class StartPaymentResult(
    val orderId: String,
    val orderName: String,
    val customerName: String?,
    val customerKey: String,
    val amount: Long,
    val clientKey: String,
    val successUrl: String,
    val failUrl: String,
)

data class ConfirmPaymentCommand(
    val paymentKey: String,
    val orderId: String,
    val amount: Long,
)

data class RecordPaymentFailureCommand(
    val orderId: String?,
    val code: String?,
    val message: String?,
)

data class PaymentFailureView(
    val code: String,
    val message: String,
)

data class PaymentStatusResult(
    val orderId: String,
    val orderName: String,
    val customerName: String?,
    val amount: Long,
    val paymentStatus: String,
    val paymentKey: String?,
    val method: String?,
    val approvedAt: OffsetDateTime?,
    val failure: PaymentFailureView?,
) {
    companion object {
        fun from(snapshot: PaymentOrderSnapshot, paymentSession: PaymentSession): PaymentStatusResult =
            PaymentStatusResult(
                orderId = paymentSession.orderId,
                orderName = paymentSession.orderName.ifBlank { snapshot.orderName },
                customerName = paymentSession.customerName ?: snapshot.customerName,
                amount = paymentSession.paymentAmount.value,
                paymentStatus = paymentSession.status.name,
                paymentKey = paymentSession.paymentKey,
                method = paymentSession.method,
                approvedAt = paymentSession.approvedAt,
                failure = paymentSession.failure?.let { PaymentFailureView(it.code, it.message) },
            )
    }
}

data class PaymentFailureResult(
    val orderId: String?,
    val paymentStatus: String?,
    val failure: PaymentFailureView?,
)

@Service
class GetPayableOrdersUseCase(
    private val orderPaymentSnapshotPort: OrderPaymentSnapshotPort,
) {
    fun get(): List<PayableOrderSummary> = orderPaymentSnapshotPort.findPayableOrders().map {
        PayableOrderSummary(
            orderId = it.orderId,
            orderName = it.orderName,
            customerName = it.customerName,
            amount = it.payableAmount.value,
            paymentAllowed = it.paymentAllowed,
        )
    }
}

@Service
class StartPaymentUseCase(
    private val orderPaymentSnapshotPort: OrderPaymentSnapshotPort,
    private val paymentSessionRepository: PaymentSessionRepository,
    private val checkoutConfigurationPort: CheckoutConfigurationPort,
    private val clock: Clock,
) {
    @Transactional
    fun start(command: StartPaymentCommand): StartPaymentResult {
        val snapshot = orderPaymentSnapshotPort.findPayableOrder(command.orderId)
            ?: throw PayableOrderNotFoundException(command.orderId)
        val existingSession = paymentSessionRepository.findByOrderId(command.orderId)
        val now = OffsetDateTime.now(clock)
        val paymentSession = when (existingSession?.status) {
            null -> PaymentSession.start(snapshot, now)
            PaymentSessionStatus.FAILED ->
                PaymentSession.start(snapshot, now)
            PaymentSessionStatus.READY ->
                existingSession
            PaymentSessionStatus.CONFIRMED ->
                throw me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException("이미 결제가 완료된 주문입니다.")
        }
        paymentSessionRepository.save(paymentSession)

        return StartPaymentResult(
            orderId = paymentSession.orderId,
            orderName = paymentSession.orderName,
            customerName = paymentSession.customerName,
            customerKey = CustomerKey.fromCustomerId(paymentSession.customerId).value,
            amount = paymentSession.paymentAmount.value,
            clientKey = checkoutConfigurationPort.clientKey(),
            successUrl = checkoutConfigurationPort.successUrl(),
            failUrl = checkoutConfigurationPort.failUrl(),
        )
    }
}

@Service
class ConfirmPaymentUseCase(
    private val orderPaymentSnapshotPort: OrderPaymentSnapshotPort,
    private val paymentSessionRepository: PaymentSessionRepository,
    private val tossPaymentPort: TossPaymentPort,
    private val paymentConsistencyPolicy: PaymentConsistencyPolicy,
    private val clock: Clock,
) {
    @Transactional
    fun confirm(command: ConfirmPaymentCommand): PaymentStatusResult {
        val snapshot = orderPaymentSnapshotPort.findPayableOrder(command.orderId)
            ?: throw PayableOrderNotFoundException(command.orderId)
        val paymentSession = paymentSessionRepository.findByOrderId(command.orderId)
            ?: throw PaymentSessionNotFoundException(command.orderId)
        val callback = PaymentSuccessCallback(
            paymentKey = command.paymentKey,
            orderId = command.orderId,
            amount = Money.won(command.amount),
        )
        paymentConsistencyPolicy.validateBeforeConfirmation(snapshot, paymentSession, callback)

        return try {
            val confirmation = tossPaymentPort.confirm(
                paymentKey = command.paymentKey,
                orderId = command.orderId,
                amount = callback.amount,
            )
            val confirmedSession = paymentSessionRepository.save(paymentSession.confirm(confirmation))
            PaymentStatusResult.from(snapshot, confirmedSession)
        } catch (ex: ExternalPaymentConfirmationException) {
            val failedSession = paymentSessionRepository.save(
                paymentSession.fail(ex.code, ex.message, OffsetDateTime.now(clock)),
            )
            PaymentStatusResult.from(snapshot, failedSession)
            throw ex
        } catch (ex: RuntimeException) {
            paymentSessionRepository.save(
                paymentSession.fail(
                    code = ex::class.simpleName ?: "PAYMENT_CONFIRMATION_FAILED",
                    message = ex.message ?: "결제 승인에 실패했습니다.",
                    updatedAt = OffsetDateTime.now(clock),
                ),
            )
            throw ex
        }
    }
}

@Service
class HandlePaymentFailureUseCase(
    private val orderPaymentSnapshotPort: OrderPaymentSnapshotPort,
    private val paymentSessionRepository: PaymentSessionRepository,
    private val clock: Clock,
) {
    @Transactional
    fun handle(command: RecordPaymentFailureCommand): PaymentFailureResult {
        if (command.orderId.isNullOrBlank()) {
            return PaymentFailureResult(
                orderId = null,
                paymentStatus = null,
                failure = PaymentFailureView(
                    code = command.code ?: "PAYMENT_FAILED",
                    message = command.message ?: "사용자가 결제를 취소했거나 인증에 실패했습니다.",
                ),
            )
        }

        val snapshot = orderPaymentSnapshotPort.findPayableOrder(command.orderId)
            ?: throw PayableOrderNotFoundException(command.orderId)
        val paymentSession = paymentSessionRepository.findByOrderId(command.orderId)
            ?: PaymentSession.start(snapshot, OffsetDateTime.now(clock))
        val failedSession = paymentSessionRepository.save(
            paymentSession.fail(
                code = command.code ?: "PAYMENT_FAILED",
                message = command.message ?: "사용자가 결제를 취소했거나 인증에 실패했습니다.",
                updatedAt = OffsetDateTime.now(clock),
            ),
        )
        return PaymentFailureResult(
            orderId = failedSession.orderId,
            paymentStatus = failedSession.status.name,
            failure = failedSession.failure?.let { PaymentFailureView(it.code, it.message) },
        )
    }
}

@Service
class GetPaymentStatusUseCase(
    private val orderPaymentSnapshotPort: OrderPaymentSnapshotPort,
    private val paymentSessionRepository: PaymentSessionRepository,
) {
    fun get(orderId: String): PaymentStatusResult {
        val snapshot = orderPaymentSnapshotPort.findPayableOrder(orderId) ?: throw PayableOrderNotFoundException(orderId)
        val paymentSession = paymentSessionRepository.findByOrderId(orderId)
            ?: throw PaymentSessionNotFoundException(orderId)
        return PaymentStatusResult.from(snapshot, paymentSession)
    }
}
