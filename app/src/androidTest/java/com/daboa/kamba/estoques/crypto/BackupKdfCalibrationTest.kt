package com.daboa.kamba.estoques.crypto

import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.security.spec.PBEKeySpec
import javax.crypto.SecretKeyFactory

/**
 * Emulator-only preliminary PBKDF2 timing probe.
 *
 * This is diagnostic evidence, not a production parameter decision:
 * CI emulator timings are not representative of physical low-end devices.
 */
@RunWith(AndroidJUnit4::class)
class BackupKdfCalibrationTest {

    @Test
    fun measurePbkdf2Sha256CandidateProfiles() {
        val password = "DABOA calibration phrase".toCharArray()
        val salt = ByteArray(16) { it.toByte() }
        val profiles = listOf(200_000, 400_000, 600_000)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")

        try {
            Log.i(
                TAG,
                "DEVICE sdk=${Build.VERSION.SDK_INT} model=${Build.MODEL} hardware=${Build.HARDWARE}"
            )

            profiles.forEach { iterations ->
                derive(factory, password, salt, iterations).fill(0) // warm-up
                val samples = (1..SAMPLE_COUNT).map {
                    val started = SystemClock.elapsedRealtimeNanos()
                    val key = derive(factory, password, salt, iterations)
                    val elapsedMs = (SystemClock.elapsedRealtimeNanos() - started) / 1_000_000.0
                    assertEquals(32, key.size)
                    key.fill(0)
                    elapsedMs
                }.sorted()

                val median = samples[samples.size / 2]
                Log.i(
                    TAG,
                    "PBKDF2_RESULT iterations=$iterations samples_ms=${samples.joinToString(",")} median_ms=$median"
                )
            }
        } finally {
            password.fill('\u0000')
            salt.fill(0)
        }
    }

    private fun derive(
        factory: SecretKeyFactory,
        password: CharArray,
        salt: ByteArray,
        iterations: Int
    ): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private companion object {
        const val TAG = "DABOA_KDF_CALIBRATION"
        const val SAMPLE_COUNT = 5
    }
}
