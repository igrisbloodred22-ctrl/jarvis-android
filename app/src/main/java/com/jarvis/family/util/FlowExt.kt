package com.jarvis.family.util

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Null-safe first value for DataStore/settings flows. */
suspend fun <T> Flow<T>.firstOrNull(): T? = try {
    first()
} catch (_: NoSuchElementException) {
    null
}
