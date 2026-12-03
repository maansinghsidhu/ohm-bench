package io.appfactory.ohmbench.platform

import android.app.Activity

interface InAppReviewHelper {
    fun requestReviewIfEligible(activity: Activity)
}
