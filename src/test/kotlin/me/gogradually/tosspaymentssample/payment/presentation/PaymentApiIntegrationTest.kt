package me.gogradually.tosspaymentssample.payment.presentation

import me.gogradually.tosspaymentssample.payment.application.port.TossPaymentPort
import me.gogradually.tosspaymentssample.payment.domain.CustomerKey
import me.gogradually.tosspaymentssample.payment.domain.Money
import me.gogradually.tosspaymentssample.payment.domain.PaymentConfirmation
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import java.time.OffsetDateTime

@SpringBootTest
@Import(PaymentApiIntegrationTest.TestTossConfiguration::class)
class PaymentApiIntegrationTest {
    @Autowired
    lateinit var webApplicationContext: WebApplicationContext

    private val mockMvc: MockMvc by lazy {
        MockMvcBuilders.webAppContextSetup(webApplicationContext).build()
    }

    @Test
    fun `returns available payable orders`() {
        mockMvc.perform(get("/api/payments/available-orders"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].orderId").value("order-book-1001"))
            .andExpect(jsonPath("$[0].amount").value(42_000))
    }

    @Test
    fun `starts payment session`() {
        mockMvc.perform(
            post("/api/payments/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"orderId":"order-book-1001"}"""),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.orderName").value("Payments Handbook"))
            .andExpect(jsonPath("$.customerKey").value(CustomerKey.fromCustomerId("customer.hong").value))
            .andExpect(jsonPath("$.amount").value(42_000))
    }

    @Test
    fun `confirms started payment session`() {
        mockMvc.perform(
            post("/api/payments/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"orderId":"order-book-1001"}"""),
        ).andExpect(status().isOk)

        mockMvc.perform(
            post("/api/payments/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"paymentKey":"payment-key","orderId":"order-book-1001","amount":42000}"""),
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.paymentStatus").value("CONFIRMED"))
            .andExpect(jsonPath("$.paymentKey").value("payment-key"))
    }

    @Test
    fun `returns validation error for unknown order`() {
        mockMvc.perform(
            post("/api/payments/start")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"orderId":"missing-order"}"""),
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value(containsString("결제 가능한 주문을 찾을 수 없습니다")))
    }

    @TestConfiguration
    class TestTossConfiguration {
        @Bean
        @Primary
        fun testTossPaymentPort(): TossPaymentPort = object : TossPaymentPort {
            override fun confirm(paymentKey: String, orderId: String, amount: Money): PaymentConfirmation =
                PaymentConfirmation(
                    paymentKey = paymentKey,
                    orderId = orderId,
                    totalAmount = amount,
                    method = "카드",
                    approvedAt = OffsetDateTime.parse("2026-03-13T12:30:00Z"),
                    rawStatus = "DONE",
                )
        }
    }
}
