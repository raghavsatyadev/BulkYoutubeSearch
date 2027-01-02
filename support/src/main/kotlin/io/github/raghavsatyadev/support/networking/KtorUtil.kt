package io.github.raghavsatyadev.support.networking

import android.util.Log
import io.github.raghavsatyadev.support.BuildConfig
import io.github.raghavsatyadev.support.StorageUtils
import io.github.raghavsatyadev.support.extensions.serializer.kotlinJsonSerializer
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import java.io.File
import kotlinx.serialization.json.Json

object KtorUtil {
  // YouTube adds and drops reply fields over time, and that must not fail a search.
  private val networkJson =
    Json(kotlinJsonSerializer) {
      ignoreUnknownKeys = true
      coerceInputValues = true
    }

  private val apiKeyUrlRegex = Regex("""([?&]key=)[^&\s]+""")

  @Volatile
  var httpClient: HttpClient
    private set

  init {
    // Wipe any legacy unencrypted disk HttpCache directory that previously cached `&key=` URLs.
    runCatching { File(StorageUtils.getCacheDirectory(), "networking").deleteRecursively() }

    httpClient =
      HttpClient(Android) {
        expectSuccess = true
        install(ContentNegotiation) { json(networkJson) }
        if (BuildConfig.DEBUG) {
          install(Logging) {
            level = LogLevel.INFO
            logger =
              object : Logger {
                override fun log(message: String) {
                  Log.d("KtorHttp", apiKeyUrlRegex.replace(message, "$1[REDACTED]"))
                }
              }
          }
        }
        install(HttpRequestRetry) {
          retryOnServerErrors(3)
          exponentialDelay()
          modifyRequest { request -> request.headers.append("x-retry-count", 2.toString()) }
        }
        // Do not install disk HttpCache on YouTube Data API v3 calls: request URLs carry `&key=`.
        install(HttpTimeout) {
          requestTimeoutMillis = 10000
          connectTimeoutMillis = 10000
          socketTimeoutMillis = 10000
        }
      }
  }
}
