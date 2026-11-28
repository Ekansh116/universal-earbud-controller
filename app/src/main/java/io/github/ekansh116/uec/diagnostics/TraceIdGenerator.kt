package io.github.ekansh116.uec.diagnostics

import java.util.concurrent.atomic.AtomicLong

/**
 * Generates monotonic unique IDs for tracing a single received input from
 * raw KeyEvent arrival through mapping resolution and final execution outcome.
 */
object TraceIdGenerator {
    private val counter = AtomicLong(1L)

    fun nextId(): Long = counter.getAndIncrement()
}
