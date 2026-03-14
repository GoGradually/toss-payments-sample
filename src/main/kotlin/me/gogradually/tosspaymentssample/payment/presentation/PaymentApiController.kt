package me.gogradually.tosspaymentssample.payment.presentation

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import me.gogradually.tosspaymentssample.payment.application.usecase.ConfirmPaymentCommand
import me.gogradually.tosspaymentssample.payment.application.usecase.ConfirmPaymentUseCase
import me.gogradually.tosspaymentssample.payment.application.usecase.GetPayableOrdersUseCase
import me.gogradually.tosspaymentssample.payment.application.usecase.GetPaymentStatusUseCase
import me.gogradually.tosspaymentssample.payment.application.usecase.HandlePaymentFailureUseCase
import me.gogradually.tosspaymentssample.payment.application.usecase.PaymentFailureResult
import me.gogradually.tosspaymentssample.payment.application.usecase.RecordPaymentFailureCommand
import me.gogradually.tosspaymentssample.payment.application.usecase.StartPaymentCommand
import me.gogradually.tosspaymentssample.payment.application.usecase.StartPaymentUseCase
import me.gogradually.tosspaymentssample.payment.domain.error.PayableOrderNotFoundException
import me.gogradually.tosspaymentssample.payment.domain.error.PaymentModuleException
import me.gogradually.tosspaymentssample.payment.domain.error.PaymentSessionNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice

@Validated
@RestController
@RequestMapping("/api/payments")
class PaymentApiController(
    private val getPayableOrdersUseCase: GetPayableOrdersUseCase,
    private val startPaymentUseCase: StartPaymentUseCase,
    private val confirmPaymentUseCase: ConfirmPaymentUseCase,
    private val handlePaymentFailureUseCase: HandlePaymentFailureUseCase,
    private val getPaymentStatusUseCase: GetPaymentStatusUseCase,
) {
    @GetMapping("/available-orders")
    fun availableOrders() = getPayableOrdersUseCase.get()

    @PostMapping("/start")
    fun start(@Valid @RequestBody request: StartPaymentRequest) = startPaymentUseCase.start(
        StartPaymentCommand(orderId = request.orderId),
    )

    @PostMapping("/confirm")
    fun confirm(@Valid @RequestBody request: ConfirmPaymentRequest) = confirmPaymentUseCase.confirm(
        ConfirmPaymentCommand(
            paymentKey = request.paymentKey,
            orderId = request.orderId,
            amount = request.amount,
        ),
    )

    @PostMapping("/fail")
    fun fail(@RequestBody request: PaymentFailureRequest): PaymentFailureResult =
        handlePaymentFailureUseCase.handle(
            RecordPaymentFailureCommand(
                orderId = request.orderId,
                code = request.code,
                message = request.message,
            ),
        )

    @GetMapping("/{orderId}")
    fun status(@PathVariable orderId: String) = getPaymentStatusUseCase.get(orderId)
}

data class StartPaymentRequest(
    @field:NotBlank
    val orderId: String,
)

data class ConfirmPaymentRequest(
    @field:NotBlank
    val paymentKey: String,
    @field:NotBlank
    val orderId: String,
    val amount: Long,
)

data class PaymentFailureRequest(
    val orderId: String? = null,
    val code: String? = null,
    val message: String? = null,
)

@RestControllerAdvice
class PaymentExceptionHandler {
    @ExceptionHandler(PayableOrderNotFoundException::class, PaymentSessionNotFoundException::class)
    fun handleNotFound(ex: RuntimeException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(mapOf("message" to (ex.message ?: "결제 관련 리소스를 찾을 수 없습니다.")))

    @ExceptionHandler(PaymentModuleException::class)
    fun handleBadRequest(ex: PaymentModuleException): ResponseEntity<Map<String, String>> =
        ResponseEntity.badRequest().body(mapOf("message" to (ex.message ?: "결제 요청 처리에 실패했습니다.")))
}
