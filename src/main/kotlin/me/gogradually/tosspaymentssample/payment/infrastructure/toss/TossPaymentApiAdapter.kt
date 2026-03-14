package me.gogradually.tosspaymentssample.payment.infrastructure.toss

import me.gogradually.tosspaymentssample.payment.application.port.TossPaymentPort
import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentConfirmation
import me.gogradually.tosspaymentssample.payment.domain.error.ExternalPaymentConfirmationException
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import tools.jackson.databind.ObjectMapper
import java.nio.charset.StandardCharsets
import java.time.OffsetDateTime
import java.util.Base64

@Component
class TossPaymentApiAdapter(
    restClientBuilder: RestClient.Builder,
    private val objectMapper: ObjectMapper,
    private val properties: TossPaymentsProperties,
) : TossPaymentPort {
    private val restClient = restClientBuilder
        .baseUrl(properties.apiBaseUrl)
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic ${encodeBasicCredentials(properties.secretKey)}")
        .build()

    override fun confirm(paymentKey: String, orderId: String, amount: Money): PaymentConfirmation {
        return try {
            val response = restClient.post()
                .uri("/v1/payments/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .body(TossConfirmRequest(paymentKey = paymentKey, orderId = orderId, amount = amount.value))
                .retrieve()
                .body(TossConfirmResponse::class.java)
                ?: throw ExternalPaymentConfirmationException("EMPTY_CONFIRMATION", "토스 결제 승인 응답이 비어 있습니다.")

            PaymentConfirmation(
                paymentKey = response.paymentKey,
                orderId = response.orderId,
                totalAmount = Money.won(response.totalAmount),
                method = response.method,
                approvedAt = response.approvedAt?.let(OffsetDateTime::parse) ?: OffsetDateTime.now(),
                rawStatus = response.status,
            )
        } catch (ex: RestClientResponseException) {
            val error = ex.responseBodyAsString
                .takeIf { it.isNotBlank() }
                ?.let { runCatching { objectMapper.readValue(it, TossErrorResponse::class.java) }.getOrNull() }
            throw ExternalPaymentConfirmationException(
                code = error?.code ?: "TOSS_CONFIRM_FAILED",
                message = error?.message ?: "토스 결제 승인에 실패했습니다.",
            )
        }
    }

    private fun encodeBasicCredentials(secretKey: String): String {
        val source = "$secretKey:"
        return Base64.getEncoder().encodeToString(source.toByteArray(StandardCharsets.UTF_8))
    }
}

data class TossConfirmRequest(
    val paymentKey: String,
    val orderId: String,
    val amount: Long,
)

data class TossConfirmResponse(
    val paymentKey: String,
    val orderId: String,
    val totalAmount: Long,
    val method: String?,
    val approvedAt: String?,
    val status: String,
)

data class TossErrorResponse(
    val code: String?,
    val message: String?,
)
