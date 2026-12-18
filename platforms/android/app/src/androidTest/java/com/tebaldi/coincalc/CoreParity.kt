package com.tebaldi.coincalc

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.tebaldi.coincalc.service.MathEvaluator
import com.tebaldi.coincalc.service.NativeCore

class CoreParity : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val result = Bundle()
        try {
            check(MathEvaluator.evaluate("0,1 + 0,2") == 0.3)
            check(MathEvaluator.evaluate("1/0") == null)
            check(NativeCore.convert("20 + 0.01", 5.0, 1.0, 1.0, 2) == "100.05")
            check(NativeCore.convert("-2,5", 0.003, 1000.0, 1.0, 2) == "-7.50")
            check(NativeCore.run(2, "20", "5", "4", "3.5") == "107.64\n100\n4\n3.64\n0")
            check(NativeCore.run(7, "awesome", "30y", 0, 1)?.lineSequence()?.first() == "bcb\t30y")
            result.putString("stream", "COINCALC_PARITY_OK")
            finish(Activity.RESULT_OK, result)
        } catch (error: Throwable) {
            result.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, result)
        }
    }
}
