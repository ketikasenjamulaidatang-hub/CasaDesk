package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object CasaOsClientFactory {
  val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .writeTimeout(12, TimeUnit.SECONDS)
    .addInterceptor(
      HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
      },
    )
    .build()

  private val serviceCache = ConcurrentHashMap<String, CasaOsApiService>()

  fun normalizeBaseUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    val withScheme = when {
      trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
      else -> "http://$trimmed"
    }
    return withScheme.trimEnd('/') + "/"
  }

  fun isValidUrl(rawUrl: String): Boolean {
    val normalized = normalizeBaseUrl(rawUrl)
    return try {
      val parsed = java.net.URI(normalized)
      val schemeValid = parsed.scheme.equals("http", true) || parsed.scheme.equals("https", true)
      val hostValid = !parsed.host.isNullOrBlank()
      schemeValid && hostValid
    } catch (_: Exception) {
      false
    }
  }

  fun getService(rawBaseUrl: String): CasaOsApiService {
    val normalized = normalizeBaseUrl(rawBaseUrl)
    return serviceCache.getOrPut(normalized) {
      Retrofit.Builder()
        .baseUrl(normalized)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(CasaOsApiService::class.java)
    }
  }
}
