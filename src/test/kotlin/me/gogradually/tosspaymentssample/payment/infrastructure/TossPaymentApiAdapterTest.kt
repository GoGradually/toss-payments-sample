package me.gogradually.tosspaymentssample.payment.infrastructure

import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.infrastructure.toss.TossPaymentApiAdapter
import me.gogradually.tosspaymentssample.payment.infrastructure.toss.TossPaymentsProperties
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import tools.jackson.module.kotlin.KotlinModule
import java.util.Base64
import kotlin.test.assertEquals

class TossPaymentApiAdapterTest {
    @Test
    fun `sends confirm request with basic auth`() {
        val builder = RestClient.builder()
        val server = MockRestServiceServer.bindTo(builder).build()
        val adapter = TossPaymentApiAdapter(
            restClientBuilder = builder,
            objectMapper = JsonMapper.builder().addModule(KotlinModule.Builder().build()).build(),
            properties = TossPaymentsProperties(
                clientKey = "client-key",
                secretKey = "secret-key",
                apiBaseUrl = "https://api.tosspayments.com",
                frontendBaseUrl = "http://localhost:5173",
            ),
        )

        server.expect(requestTo("https://api.tosspayments.com/v1/payments/confirm"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Basic ${basic("secret-key")}"))
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(content().json("""{"paymentKey":"pay_123","orderId":"order-book-1001","amount":42000}"""))
            .andRespond(
                withSuccess(
                    """
                    {
                      "paymentKey": "pay_123",
                      "orderId": "order-book-1001",
                      "totalAmount": 42000,
                      "method": "카드",
                      "approvedAt": "2026-03-13T12:30:00+00:00",
                      "status": "DONE"
                    }
                    """.trimIndent(),
                    MediaType.APPLICATION_JSON,
                ),
            )

        val confirmation = adapter.confirm("pay_123", "order-book-1001", Money.won(42_000))

        assertEquals("pay_123", confirmation.paymentKey)
        assertEquals(42_000, confirmation.totalAmount.value)
        server.verify()
    }

    private fun basic(secretKey: String): String =
        Base64.getEncoder().encodeToString("$secretKey:".toByteArray())
}

