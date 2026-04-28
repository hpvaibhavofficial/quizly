package com.example.quizz_app.utils

import android.content.Context
import com.example.quizz_app.R
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Maps API/network failures to user-visible strings (avoid blaming "internet" for 401 / server bugs).
 */
object ApiErrorMessages {

    fun profileSaveFailed(context: Context, t: Throwable): String {
        findHttpException(t)?.let { http ->
            return when (http.code()) {
                401, 403 -> context.getString(R.string.profile_save_error_auth)
                404 -> context.getString(R.string.profile_save_error_not_found)
                in 500..599 -> {
                    val detail = parseSpringErrorBody(http)
                    if (!detail.isNullOrBlank()) {
                        context.getString(R.string.profile_save_error_server_detail, detail)
                    } else {
                        context.getString(R.string.profile_save_error_server)
                    }
                }
                else -> context.getString(R.string.profile_save_error_http, http.code())
            }
        }

        val root = t.cause ?: t
        return when (root) {
            is JsonSyntaxException ->
                context.getString(R.string.profile_save_error_bad_response)
            is UnknownHostException -> context.getString(R.string.profile_save_error_host)
            is SocketTimeoutException, is ConnectException ->
                context.getString(R.string.profile_save_error_connection)
            is SSLException -> context.getString(R.string.profile_save_error_ssl)
            is IOException -> context.getString(R.string.profile_save_error_connection)
            else -> context.getString(R.string.profile_save_error_generic)
        }
    }

    fun quizLoadFailed(context: Context, t: Throwable): String {
        findHttpException(t)?.let { http ->
            return when (http.code()) {
                401, 403 -> context.getString(R.string.loading_error_auth)
                in 500..599 -> {
                    val detail = parseSpringErrorBody(http)
                    if (!detail.isNullOrBlank()) {
                        context.getString(R.string.loading_error_server_detail, detail)
                    } else {
                        context.getString(R.string.loading_error_server)
                    }
                }
                else -> context.getString(R.string.loading_error_http, http.code())
            }
        }

        val root = t.cause ?: t
        return when (root) {
            is JsonSyntaxException -> context.getString(R.string.loading_error_bad_response)
            is UnknownHostException -> context.getString(R.string.loading_error_host)
            is SocketTimeoutException, is ConnectException -> context.getString(R.string.loading_error_connection)
            is SSLException -> context.getString(R.string.loading_error_ssl)
            is IOException -> context.getString(R.string.loading_error_connection)
            else -> context.getString(R.string.loading_error_generic)
        }
    }

    /** Spring [ApiExceptionHandler] JSON: { "error": "...", "message": "..." } — for logcat / debugging. */
    fun springErrorDetail(t: Throwable): String? {
        val http = findHttpException(t) ?: return null
        return parseSpringErrorBody(http)
    }

    /** Spring [ApiExceptionHandler] JSON: { "error": "...", "message": "..." } */
    private fun parseSpringErrorBody(http: HttpException): String? {
        return try {
            val raw = http.response()?.errorBody()?.string() ?: return null
            val obj = JsonParser.parseString(raw).asJsonObject
            obj.get("message")?.asString?.trim()?.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    private fun findHttpException(t: Throwable): HttpException? {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is HttpException) return cur
            cur = cur.cause
        }
        return null
    }
}
