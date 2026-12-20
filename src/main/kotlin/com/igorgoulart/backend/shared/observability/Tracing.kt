package com.igorgoulart.backend.shared.observability

import io.micrometer.tracing.Tracer

internal inline fun <T> Tracer.inSpan(name: String, operation: () -> T): T {
    val span = nextSpan().name(name).start()

    try {
        withSpan(span).use {
            return operation()
        }
    } catch (error: Throwable) {
        // Exceptions may contain rejected input or database values. Export only a generic error.
        span.error(IllegalStateException("Operation failed").apply { stackTrace = emptyArray() })
        throw error
    } finally {
        span.end()
    }
}
