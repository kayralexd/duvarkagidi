package com.duvarkagidi.canli.scene

/** Çizim döngüsünde nesne oluşturmayan küçük rastgele sayı üreteci (xorshift). */
class Rand(seed: Long) {
    private var s = if (seed == 0L) 0x2545F4914F6CDD1DL else seed

    /** 0 (dahil) ile 1 (hariç) arasında */
    fun next(): Float {
        s = s xor (s shl 13)
        s = s xor (s ushr 7)
        s = s xor (s shl 17)
        return (s ushr 40).toFloat() / 16_777_216f
    }

    fun range(a: Float, b: Float) = a + (b - a) * next()
}
