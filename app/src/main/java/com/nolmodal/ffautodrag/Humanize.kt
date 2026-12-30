package com.nolmodal.ffautodrag

import kotlin.math.abs
import kotlin.random.Random

object Humanize {

    fun jitter(basePx: Int, spreadPx: Int): Int {
        val delta = (Random.nextFloat() * 2f - 1f) * spreadPx
        return (basePx + delta).toInt()
    }

    fun dragDurationMs(): Long {
        val u = Random.nextFloat()
        val skewed = if (u < 0.5f) kotlin.math.sqrt(u * 0.5f) else 1f - kotlin.math.sqrt((1f - u) * 0.5f)
        return (120 + skewed * 220).toLong()
    }

    fun preDelayMs(): Long {
        return (40 + Random.nextFloat() * 120).toLong()
    }

    fun shouldDrag(chance: Float = 0.45f): Boolean {
        return Random.nextFloat() < chance
    }

    fun interpolatePath(dx: Int, dy: Int, steps: Int): List<Pair<Int, Int>> {
        require(steps > 0) { "steps harus > 0" }
        val path = ArrayList<Pair<Int, Int>>(steps + 1)
        var accX = 0
        var accY = 0
        val exactX = dx.toDouble()
        val exactY = dy.toDouble()
        for (i in 1..steps) {
            val targetX = (exactX * i / steps).toInt()
            val targetY = (exactY * i / steps).toInt()
            path.add((targetX - accX) to (targetY - accY))
            accX = targetX
            accY = targetY
        }
        val remX = dx - accX
        val remY = dy - accY
        if (remX != 0 || remY != 0) {
            path[path.lastIndex] = (path.last().first + remX) to (path.last().second + remY)
        }
        return path
    }

    class RateLimiter(private val maxPerSec: Int) {
        private val hits = ArrayDeque<Long>()
        fun allow(nowMs: Long = System.currentTimeMillis()): Boolean {
            while (hits.isNotEmpty() && nowMs - hits.first() >= 1000) hits.removeFirst()
            if (hits.size >= maxPerSec) return false
            hits.addLast(nowMs)
            return true
        }
    }

    fun clamp(v: Int, lo: Int, hi: Int): Int = when {
        v < lo -> lo
        v > hi -> hi
        else -> v
    }

    fun absDiff(a: Int, b: Int): Int = abs(a - b)
}
