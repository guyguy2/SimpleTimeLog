package com.happypuppy.simpletimelog.ui.util

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

sealed interface UiText {
    data class DynamicString(val value: String) : UiText

    data class StringResource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    data class PluralResource(
        @param:PluralsRes val resId: Int,
        val quantity: Int,
        val args: List<Any> = listOf(quantity),
    ) : UiText

    fun asString(resources: Resources): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            resources.getString(resId)
        } else {
            resources.getString(resId, *args.toTypedArray())
        }
        is PluralResource -> resources.getQuantityString(resId, quantity, *args.toTypedArray())
    }
}
