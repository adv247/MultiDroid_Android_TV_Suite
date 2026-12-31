package com.nhantuthanh.multidroid.adb

import java.security.SecureRandom

data class AdbQrPairingSession(
    val serviceName: String,
    val password: String,
    val qrPayload: String
)

/**
 * Android 11+ Wireless Debugging QR Pairing Payload Generator (WIFI:T:ADB;S:...;P:...;;)
 */
object QrWifiPairingEngine {
    private val rng = SecureRandom()

    fun createSession(): AdbQrPairingSession {
        val svc = "MultiDroid-${100000 + rng.nextInt(900000)}"
        val pwd = (100000 + rng.nextInt(900000)).toString()
        val payload = "WIFI:T:ADB;S:$svc;P:$pwd;;"
        return AdbQrPairingSession(svc, pwd, payload)
    }

    fun buildPairCommand(hostPort: String, sixDigitCode: String): String =
        "adb pair ${hostPort.trim()} ${sixDigitCode.trim()}"

    fun buildConnectCommand(hostPort: String): String =
        "adb connect ${hostPort.trim()}"
}
