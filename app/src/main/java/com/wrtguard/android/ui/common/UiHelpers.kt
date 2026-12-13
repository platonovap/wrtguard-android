package com.wrtguard.android.ui.common

import android.content.Context
import androidx.annotation.StringRes
import com.wrtguard.android.R
import com.wrtguard.android.domain.model.ErrorType
import com.wrtguard.android.domain.model.NetworkResult

sealed interface UiMessage {
    data class Text(val value: String) : UiMessage
    data class Resource(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiMessage

    fun resolve(context: Context): String = when (this) {
        is Text -> value
        is Resource -> if (args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *args.toTypedArray())
        }
    }
}

fun NetworkResult.Error.toUiMessage(): UiMessage {
    return when (type) {
        ErrorType.UNAUTHORIZED -> UiMessage.Resource(R.string.error_unauthorized)
        ErrorType.API_DISABLED -> UiMessage.Resource(R.string.error_api_disabled)
        ErrorType.TIMEOUT -> UiMessage.Resource(R.string.error_timeout)
        ErrorType.UNREACHABLE -> UiMessage.Resource(R.string.offline_banner)
        ErrorType.VALIDATION, ErrorType.NOT_FOUND, ErrorType.UPSTREAM_ERROR -> {
            when {
                type == ErrorType.UPSTREAM_ERROR && code == "BAD_GATEWAY" ->
                    UiMessage.Resource(R.string.error_bad_gateway)
                message.isNotBlank() -> UiMessage.Text(message)
                else -> UiMessage.Resource(R.string.error_network, listOf(code ?: "HTTP"))
            }
        }
        ErrorType.UNTRUSTED_CERT -> UiMessage.Text(message)
        ErrorType.UNKNOWN -> {
            if (message.isNotBlank()) UiMessage.Resource(R.string.error_network, listOf(message))
            else UiMessage.Resource(R.string.offline_banner)
        }
    }
}

fun formatDuration(seconds: Long, context: Context): String {
    val totalMin = (seconds.coerceAtLeast(0L) + 59L) / 60L
    if (seconds > 0 && seconds < 60L) {
        return "${seconds}${context.getString(R.string.seconds_short)}"
    }
    val h = totalMin / 60L
    val m = totalMin % 60L
    val hUnit = context.getString(R.string.hours_short)
    val mUnit = context.getString(R.string.minutes_short)
    return when {
        h > 0 && m > 0 -> "$h$hUnit $m$mUnit"
        h > 0 -> "$h$hUnit"
        else -> "$m$mUnit"
    }
}
