package me.gogradually.tosspaymentssample.payment.domain

import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CustomerKeyTest {
    @Test
    fun `creates toss compatible customer key from customer id`() {
        val customerKey = CustomerKey.fromCustomerId("customer.hong")

        assertEquals("cust.ZO-S2zGp3HaqIZ9NePWnIfx7axT8m5869Xcr5PCCHpk", customerKey.value)
        assertTrue(customerKey.value.length in 2..50)
        assertTrue(customerKey.value.matches(Regex("^[A-Za-z0-9._=@-]{2,50}$")))
    }

    @Test
    fun `rejects invalid customer key literal`() {
        assertFailsWith<PaymentValidationException> {
            CustomerKey.of("한글 customer key")
        }
    }
}
