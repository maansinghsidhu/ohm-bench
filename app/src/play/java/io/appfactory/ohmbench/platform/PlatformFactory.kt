package io.appfactory.ohmbench.platform

import android.content.Context

object PlatformFactory {
    fun createEntitlementRepository(context: Context): EntitlementRepository =
        PlatformEntitlementRepository(context)
}
