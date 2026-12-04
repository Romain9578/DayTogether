package com.daytogether.app

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.AndroidJUnitRunner

internal const val ISOLATED_PACKAGE = "com.daytogether.app.instrumentation"

class IsolatedTestRunner : AndroidJUnitRunner() {
    override fun onStart() {
        isolatedTargetContext()
        super.onStart()
    }
}

internal fun isolatedTargetContext(): Context {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    check(context.packageName == ISOLATED_PACKAGE) {
        "Instrumented tests require $ISOLATED_PACKAGE, but target ${context.packageName}."
    }
    return context
}
