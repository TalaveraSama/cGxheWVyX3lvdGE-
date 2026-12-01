package com.nova.iptv.data.remote

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Lenient JSON that ignores unknown fields and coerces bad values. */
@OptIn(ExperimentalSerializationApi::class)
val novaJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
}

private val mediaType = "application/json".toMediaType()

fun buildOkHttp(logging: Boolean = false): OkHttpClient {
    val builder = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        // IPTV portals often return JSON with a wrong Content-Type (text/html);
        // rewrite it so the JSON converter accepts the body.
        .addInterceptor { chain ->
            val response = chain.proceed(chain.request())
            val body = response.body
            if (body != null && !body.contentType().toString().contains("json", ignoreCase = true)) {
                response.newBuilder()
                    .header("Content-Type", "application/json")
                    .build()
            } else {
                response
            }
        }
    if (logging) {
        builder.addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
    }
    return builder.build()
}

fun buildRetrofit(baseUrl: String, client: OkHttpClient = buildOkHttp()): Retrofit {
    require(baseUrl.endsWith("/")) { "Retrofit baseUrl must end with '/': $baseUrl" }
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(novaJson.asConverterFactory(mediaType))
        .build()
}
