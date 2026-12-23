package com.tebaldi.coincalc

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.tebaldi.coincalc.model.fittingUnit
import com.tebaldi.coincalc.model.rateText
import com.tebaldi.coincalc.service.MathEvaluator
import com.tebaldi.coincalc.service.NativeCore
import com.tebaldi.coincalc.service.selectAndroidUpdate
import org.json.JSONArray
import org.json.JSONObject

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
            check(fittingUnit("BTC", "BTC", 0.00211, 2) == "sat" && fittingUnit("BTC", "BTC", 0.00211, 3) == "BTC")
            check(fittingUnit("BTC", "mBTC", 0.00211, 2) == "mBTC" && fittingUnit("BTC", null, 0.0, 2) == "BTC")
            check(fittingUnit("ETH", "sat", 0.0001, 2) == "Gwei" && fittingUnit("XRP", null, 0.0001, 2) == null)
            check(rateText(0.0000211, "BTC", 2) == "2110.00 sat" && rateText(0.18, "USD", 2) == "0.18 USD")
            check(fittingUnit("BTC", "BTC", 0.00211, 2, auto = false) == "BTC" && rateText(0.0000211, "BTC", 2, auto = false) == "0.00 BTC")
            val releases = JSONArray()
            fun release(tag: String, name: String, preview: Boolean = false, draft: Boolean = false) {
                val asset = JSONObject().put("name", name).put(
                    "browser_download_url",
                    "https://github.com/TebaldiMaster/CoinCalc/releases/download/$tag/$name",
                )
                releases.put(JSONObject().put("tag_name", tag).put("prerelease", preview)
                    .put("draft", draft).put("assets", JSONArray().put(asset)))
            }
            release("android-v0.4.4.1", "CoinCalc-android-kotlin.apk")
            release("android-v0.5.2.1-r1", "CoinCalc-android-0.5.2.1.apk", preview = true)
            release("android-v0.5.2.1-r10", "CoinCalc-android-0.5.2.1.apk", preview = true)
            release("windows-v9.0.0", "CoinCalc-android-kotlin.apk")
            release("android-v9.0.0", "CoinCalc-android-kotlin.apk", draft = true)
            release("v9.0.0", "CoinCalc-linux-all.deb")
            check(selectAndroidUpdate(releases, "0.4.0").latestVersion == "android-v0.4.4.1")
            val preview = selectAndroidUpdate(releases, "0.5.2", includeExperimental = true)
            check(preview.channel == "experimental" && preview.latestVersion == "android-v0.5.2.1-r10")
            check(selectAndroidUpdate(releases, "0.5.2.1", includeExperimental = true).status == "up_to_date")
            result.putString("stream", "COINCALC_PARITY_OK")
            finish(Activity.RESULT_OK, result)
        } catch (error: Throwable) {
            result.putString("stream", error.stackTraceToString())
            finish(Activity.RESULT_CANCELED, result)
        }
    }
}
