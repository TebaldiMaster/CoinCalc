package com.tebaldi.coincalc.service

object NativeCore {
    init {
        System.loadLibrary("coincalc_jni")
        val version = abiVersion()
        check((version ushr 16) == 1 && (version and 0xffff) >= 1) {
            "CoinCalc requires native core ABI 1.1."
        }
    }

    private external fun abiVersion(): Int
    private external fun invoke(operation: Int, request: ByteArray): ByteArray?

    fun run(operation: Int, vararg fields: Any): String? {
        val text = fields.map(Any::toString)
        if (text.any { '\n' in it }) return null
        return invoke(operation, text.joinToString("\n").encodeToByteArray())?.decodeToString()
    }

    fun convert(raw: String, rate: Double, sourceScale: Double, targetScale: Double, decimals: Int): String? =
        run(11, raw, rate, sourceScale, targetScale, decimals)
}
