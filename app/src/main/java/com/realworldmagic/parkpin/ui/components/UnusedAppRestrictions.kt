package com.realworldmagic.parkpin.ui.components

import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.PackageManagerCompat
import androidx.core.content.UnusedAppRestrictionsConstants
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.realworldmagic.parkpin.ui.util.openAppSettings

/**
 * Android removes permissions from apps that go unused for a few months and, from Android 12,
 * also stops their alarms and notifications.
 */
class UnusedAppRestrictions internal constructor(
    /** True when Android may do this to ParkPin; false when it is off, missing or unknown. */
    val active: Boolean,
    /** Name of the switch on this Android version. */
    val switchName: String,
    val openSettings: () -> Unit,
)

@Composable
fun rememberUnusedAppRestrictions(): UnusedAppRestrictions {
    val context = LocalContext.current
    var active by remember { mutableStateOf(false) }
    // Re-read on every resume, so turning the switch off hides the hint straight away.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { checkRestrictions(context) { active = it } }
    // Android requires startActivityForResult for this screen even though the result is unused.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    return UnusedAppRestrictions(active, switchName()) {
        try {
            launcher.launch(IntentCompat.createManageUnusedAppRestrictionsIntent(context, context.packageName))
        } catch (e: Exception) {
            context.openAppSettings()
        }
    }
}

private fun checkRestrictions(context: Context, onResult: (Boolean) -> Unit) {
    val status = PackageManagerCompat.getUnusedAppRestrictionsStatus(context)
    status.addListener({
        val value = try {
            status.get()
        } catch (e: Exception) {
            UnusedAppRestrictionsConstants.ERROR
        }
        onResult(
            value == UnusedAppRestrictionsConstants.API_30_BACKPORT ||
                value == UnusedAppRestrictionsConstants.API_30 ||
                value == UnusedAppRestrictionsConstants.API_31,
        )
    }, ContextCompat.getMainExecutor(context))
}

private fun switchName(): String = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> "Pause app activity if unused"
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> "Remove permissions and free up space"
    else -> "Remove permissions if app isn\u2019t used"
}
