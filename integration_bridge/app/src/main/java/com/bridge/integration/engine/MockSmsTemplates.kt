package com.bridge.integration.engine

import com.bridge.integration.model.SimulatedSmsEvent
import java.util.Random

object MockSmsTemplates {

    val SCENARIOS = listOf(
        "BANKING_OTP",
        "TELECOM_DLT",
        "MARIO_DLT_TEST",
        "CARD_TRANSACTION",
        "GOVT_AUTH"
    )

    private val random = Random()

    fun generateEvent(scenario: String, nonce: Long): SimulatedSmsEvent {
        val eventId = "SIM-$nonce-${System.currentTimeMillis() % 10000}"
        val otp = 100000 + random.nextInt(900000)

        return when (scenario) {
            "BANKING_OTP" -> SimulatedSmsEvent(
                eventId = eventId,
                sender = "AD-HDFCBK-S",
                body = "Your OTP for transaction of Rs 1,499.00 is $otp. Valid for 10 minutes. Do not share with anyone.",
                scenario = scenario,
                simSlot = 0
            )
            "TELECOM_DLT" -> SimulatedSmsEvent(
                eventId = eventId,
                sender = "VM-JIO-S",
                body = "100% daily high-speed data quota consumed. Recharge now with 1.5GB add-on plan. Ref #$otp.",
                scenario = scenario,
                simSlot = 0
            )
            "MARIO_DLT_TEST" -> SimulatedSmsEvent(
                eventId = eventId,
                sender = "VM-MARIO-S",
                body = "MARIO CORE Diagnostic Pulse #$nonce Verified. Telemetry link active. Nonce: $otp.",
                scenario = scenario,
                simSlot = 0
            )
            "CARD_TRANSACTION" -> SimulatedSmsEvent(
                eventId = eventId,
                sender = "VK-ICICIB-S",
                body = "Alert: Acct XX4019 debited Rs 2,500.00 at AMAZON PAY. Ref: UPI/$otp/OK.",
                scenario = scenario,
                simSlot = 1
            )
            "GOVT_AUTH" -> SimulatedSmsEvent(
                eventId = eventId,
                sender = "AX-UIDAI-S",
                body = "Aadhaar authentication request OTP is $otp. Use to verify access. Ref #$nonce.",
                scenario = scenario,
                simSlot = 0
            )
            else -> SimulatedSmsEvent(
                eventId = eventId,
                sender = "VM-TEST-S",
                body = "Manual diagnostic injection event #$nonce with payload token $otp.",
                scenario = "CUSTOM",
                simSlot = 0
            )
        }
    }
}
