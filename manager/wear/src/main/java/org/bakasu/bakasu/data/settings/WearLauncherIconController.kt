package org.bakasu.bakasu.data.settings

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import org.bakasu.bakasu.ui.MainActivity

class WearLauncherIconController(
    private val application: Application,
) : LauncherIconController {
    override fun apply(iconIndex: Int) {
        val useAlt = iconIndex != 0
        val main = ComponentName(application, MainActivity::class.java)
        val alias = ComponentName(application.packageName, "org.bakasu.bakasu.ui.MainActivityAlias")
        application.packageManager.setComponentEnabledSetting(
            if (useAlt) alias else main,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        application.packageManager.setComponentEnabledSetting(
            if (useAlt) main else alias,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
