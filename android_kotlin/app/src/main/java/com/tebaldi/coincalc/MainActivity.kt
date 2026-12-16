package com.tebaldi.coincalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.tebaldi.coincalc.service.SessionLogger
import com.tebaldi.coincalc.ui.CoinCalcScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            SessionLogger.recordCrashReport(
                applicationContext,
                throwable::class.java.simpleName,
                throwable.stackTraceToString(),
            )
            prevHandler?.uncaughtException(thread, throwable)
        }
        enableEdgeToEdge()
        setContent {
            CoinCalcScreen()
        }
    }
}
