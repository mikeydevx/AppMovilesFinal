package org.utl.cloishop.data

import androidx.annotation.StringRes
import org.utl.cloishop.R

class ShopValidationException(@param:StringRes val messageRes: Int) : IllegalArgumentException()

internal inline fun validar(value: Boolean, message: () -> Int) {
    if (!value) throw ShopValidationException(message())
}

internal inline fun <T : Any> necesario(value: T?, message: () -> Int = { R.string.save_failed }): T {
    return value ?: throw ShopValidationException(message())
}
