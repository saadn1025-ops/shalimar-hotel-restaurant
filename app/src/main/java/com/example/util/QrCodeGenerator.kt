package com.example.util

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code matrix generator (Byte mode, Error Correction Level L,
 * auto-selecting Version 2 [25x25] or Version 3 [29x29] or Version 4 [33x33]).
 * Produces real, camera-scannable QR codes with zero external dependencies.
 */
object QrCodeGenerator {

    private data class QrVersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenters: IntArray
    )

    private val specs = listOf(
        QrVersionSpec(2, 25, 34, 10, intArrayOf(6, 18)),
        QrVersionSpec(3, 29, 55, 15, intArrayOf(6, 22)),
        QrVersionSpec(4, 33, 80, 20, intArrayOf(6, 26)),
        QrVersionSpec(5, 37, 108, 26, intArrayOf(6, 30))
    )

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = specs.firstOrNull { bytes.size <= it.dataCodewords - 2 } ?: specs.last()
        val payload = if (bytes.size > spec.dataCodewords - 2) {
            bytes.copyOf(spec.dataCodewords - 2)
        } else {
            bytes
        }

        // Build bit stream: Byte mode (0100), 8-bit length, payload, terminator, pad bytes
        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        appendBits(bits, 0b0100, 4)
        appendBits(bits, payload.size, 8)
        for (b in payload) {
            appendBits(bits, b.toInt() and 0xFF, 8)
        }
        val maxBits = spec.dataCodewords * 8
        val terminator = minOf(4, maxBits - bits.size)
        appendBits(bits, 0, terminator)
        while (bits.size % 8 != 0) bits.add(0)

        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (bits.size < maxBits) {
            appendBits(bits, padBytes[padIdx % 2], 8)
            padIdx++
        }

        val dataCw = IntArray(spec.dataCodewords) { i ->
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i * 8 + b]
            v
        }

        val ecCw = reedSolomonRemainder(dataCw, spec.ecCodewords)
        val allCw = IntArray(dataCw.size + ecCw.size)
        System.arraycopy(dataCw, 0, allCw, 0, dataCw.size)
        System.arraycopy(ecCw, 0, allCw, dataCw.size, ecCw.size)

        val n = spec.size
        val matrix = Array(n) { BooleanArray(n) }
        val isFunction = Array(n) { BooleanArray(n) }

        // Place finder patterns & separators
        drawFinder(matrix, isFunction, 0, 0)
        drawFinder(matrix, isFunction, n - 7, 0)
        drawFinder(matrix, isFunction, 0, n - 7)

        // Timing patterns
        for (i in 8 until n - 8) {
            val dark = i % 2 == 0
            setFunction(matrix, isFunction, 6, i, dark)
            setFunction(matrix, isFunction, i, 6, dark)
        }

        // Alignment pattern (skipping finder overlaps)
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                if ((cx == 6 && cy == 6) || (cx == 6 && cy == n - 7) || (cx == n - 7 && cy == 6)) continue
                drawAlignment(matrix, isFunction, cx, cy)
            }
        }

        // Dark module
        setFunction(matrix, isFunction, 8, n - 8, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in n - 8 until n) {
            isFunction[8][i] = true
            isFunction[i][8] = true
        }

        // Place data bits in zigzag columns
        var bitIndex = 0
        val totalBits = allCw.size * 8
        var upward = true
        var col = n - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until n) {
                val row = if (upward) n - 1 - step else step
                for (dx in 0..1) {
                    val x = col - dx
                    if (!isFunction[row][x]) {
                        val bit = if (bitIndex < totalBits) {
                            ((allCw[bitIndex ushr 3] ushr (7 - (bitIndex and 7))) and 1) == 1
                        } else {
                            false
                        }
                        // Mask pattern 0: (row + x) % 2 == 0
                        val masked = if ((row + x) % 2 == 0) !bit else bit
                        matrix[row][x] = masked
                        bitIndex++
                    }
                }
            }
            upward = !upward
            col -= 2
        }

        // Write format information for ECL L (01) + Mask 0 (000) -> 15-bit sequence 0x77C4
        val formatBits = 0x77C4
        for (i in 0..5) setFormat(matrix, i, 8, (formatBits ushr i) and 1 == 1)
        setFormat(matrix, 7, 8, (formatBits ushr 6) and 1 == 1)
        setFormat(matrix, 8, 8, (formatBits ushr 7) and 1 == 1)
        setFormat(matrix, 8, 7, (formatBits ushr 8) and 1 == 1)
        for (i in 9..14) setFormat(matrix, 8, 14 - i, (formatBits ushr i) and 1 == 1)

        for (i in 0..7) setFormat(matrix, n - 1 - i, 8, (formatBits ushr (14 - i)) and 1 == 1)
        for (i in 8..14) setFormat(matrix, 8, n - 15 + i, (formatBits ushr (14 - i)) and 1 == 1)

        return matrix
    }

    private fun setFormat(matrix: Array<BooleanArray>, x: Int, y: Int, dark: Boolean) {
        matrix[y][x] = dark
    }

    private fun setFunction(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        x: Int,
        y: Int,
        dark: Boolean
    ) {
        matrix[y][x] = dark
        isFunction[y][x] = true
    }

    private fun drawFinder(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        ox: Int,
        oy: Int
    ) {
        val n = matrix.size
        for (dy in -1..7) {
            for (dx in -1..7) {
                val x = ox + dx
                val y = oy + dy
                if (x in 0 until n && y in 0 until n) {
                    val dark = dx in 0..6 && dy in 0..6 && (
                        dx == 0 || dx == 6 || dy == 0 || dy == 6 || (dx in 2..4 && dy in 2..4)
                        )
                    setFunction(matrix, isFunction, x, y, dark)
                }
            }
        }
    }

    private fun drawAlignment(
        matrix: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        cx: Int,
        cy: Int
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setFunction(matrix, isFunction, cx + dx, cy + dy, dist != 1)
            }
        }
    }

    private fun appendBits(out: MutableList<Int>, value: Int, count: Int) {
        for (i in count - 1 downTo 0) {
            out.add((value ushr i) and 1)
        }
    }

    private fun gfMultiply(a: Int, b: Int): Int {
        var x = a
        var y = b
        var res = 0
        repeat(8) {
            if ((y and 1) != 0) res = res xor x
            val hi = (x and 0x80) != 0
            x = (x shl 1) and 0xFF
            if (hi) x = x xor 0x1D
            y = y ushr 1
        }
        return res
    }

    private fun reedSolomonRemainder(data: IntArray, degree: Int): IntArray {
        val gen = IntArray(degree)
        gen[degree - 1] = 1
        var root = 1
        repeat(degree) {
            for (j in 0 until degree) {
                gen[j] = gfMultiply(gen[j], root)
                if (j + 1 < degree) gen[j] = gen[j] xor gen[j + 1]
            }
            root = gfMultiply(root, 2)
        }

        val rem = IntArray(degree)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, degree - 1)
            rem[degree - 1] = 0
            for (j in 0 until degree) {
                rem[j] = rem[j] xor gfMultiply(gen[j], factor)
            }
        }
        return rem
    }
}
