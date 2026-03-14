package me.gogradually.tosspaymentssample

import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class TossPaymentsSampleApplication

fun main(args: Array<String>) {
    runApplication<TossPaymentsSampleApplication>(*args)
}
