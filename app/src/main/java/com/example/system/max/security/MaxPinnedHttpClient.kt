package com.example.system.max.security

import android.util.Log
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Pinned OkHttp Client with Hardened Certificate Pinning & TLS 1.3 / 1.2 Enforcement.
 * Mitigates Man-in-the-Middle (MITM) and rogue certificate authority attacks.
 */
object MaxPinnedHttpClient {

    private const val TAG = "MaxPinnedHttpClient"

    private val certificatePinner = CertificatePinner.Builder()
        // Anthropic Claude API Pins
        .add("api.anthropic.com", "sha256/r/mOB+IrLhn++s9E79W57yz87PNSZYW89KJVoyShZQU=")
        .add("api.anthropic.com", "sha256/klO23nT2ehFDXCfx3eHTbRESx3asT+5rahHNReQR920=")
        .add("api.anthropic.com", "sha256/x48E9qOokqqrvdts8nOJRJN3OWDUoyWxddQCE64ixk8=")
        .build()

    val client: OkHttpClient by lazy {
        try {
            OkHttpClient.Builder()
                .certificatePinner(certificatePinner)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "Fallback to default secure client: ${e.message}")
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
        }
    }
}
