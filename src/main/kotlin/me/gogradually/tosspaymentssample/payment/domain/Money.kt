package me.gogradually.tosspaymentssample.payment.domain

import me.gogradually.tosspaymentssample.payment.domain.error.PaymentValidationException

@JvmInline
value class Money private constructor(val value: Long) : Comparable<Money> {
    override fun compareTo(other: Money): Int = value.compareTo(other.value)

    operator fun plus(other: Money): Money = won(value + other.value)

    operator fun minus(other: Money): Money {
        if (value < other.value) {
            throw PaymentValidationException("금액은 0원 미만이 될 수 없습니다.")
        }
        return won(value - other.value)
    }

    operator fun times(multiplier: Int): Money {
        if (multiplier < 0) {
            throw PaymentValidationException("수량은 0 이상이어야 합니다.")
        }
        return won(value * multiplier)
    }

    fun coerceAtMost(other: Money): Money = if (this <= other) this else other

    fun isZero(): Boolean = value == 0L

    companion object {
        val ZERO: Money = Money(0)

        fun won(value: Long): Money {
            if (value < 0) {
                throw PaymentValidationException("금액은 0원 이상이어야 합니다.")
            }
            return Money(value)
        }
    }
}
