package com.prankscreenfx.app.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Manages Google User Messaging Platform (UMP) consent before AdMob initializes or loads ads.
 */
class ConsentManager(context: Context) {
    private val consentInformation: ConsentInformation =
        UserMessagingPlatform.getConsentInformation(context)

    val canRequestAds: Boolean
        get() = consentInformation.canRequestAds()

    val isPrivacyOptionsRequired: Boolean
        get() = consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    suspend fun requestConsentAndShowFormIfRequired(activity: Activity): Result<Boolean> =
        suspendCancellableCoroutine { cont ->
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) {
                            cont.resume(Result.success(consentInformation.canRequestAds()))
                        } else {
                            cont.resume(Result.success(consentInformation.canRequestAds()))
                        }
                    }
                },
                { requestError ->
                    cont.resume(Result.failure(Exception(requestError.message)))
                }
            )
        }

    fun showPrivacyOptionsForm(activity: Activity, onDismiss: (String?) -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            onDismiss(formError?.message)
        }
    }
}
