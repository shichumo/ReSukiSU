package org.bakasu.bakasu.data.settings

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import org.bakasu.bakasu.domain.model.LauncherIcon
import org.bakasu.bakasu.ui.MainActivity
import org.bakasu.bakasu.ui.MainActivityAlias
import org.bakasu.bakasu.ui.MainActivityAlias10
import org.bakasu.bakasu.ui.MainActivityAlias11
import org.bakasu.bakasu.ui.MainActivityAlias2
import org.bakasu.bakasu.ui.MainActivityAlias3
import org.bakasu.bakasu.ui.MainActivityAlias4
import org.bakasu.bakasu.ui.MainActivityAlias5
import org.bakasu.bakasu.ui.MainActivityAlias6
import org.bakasu.bakasu.ui.MainActivityAlias7
import org.bakasu.bakasu.ui.MainActivityAlias8
import org.bakasu.bakasu.ui.MainActivityAlias9

class MobileLauncherIconController(
    private val application: Application,
) : LauncherIconController {
    override fun apply(iconIndex: Int) {
        val target = iconIndex.coerceIn(0, LauncherIcon.entries.lastIndex)
        val components = listOf(
            MainActivity::class.java,
            MainActivityAlias::class.java,
            MainActivityAlias2::class.java,
            MainActivityAlias3::class.java,
            MainActivityAlias4::class.java,
            MainActivityAlias5::class.java,
            MainActivityAlias6::class.java,
            MainActivityAlias7::class.java,
            MainActivityAlias8::class.java,
            MainActivityAlias9::class.java,
            MainActivityAlias10::class.java,
            MainActivityAlias11::class.java,
        )
        components.forEachIndexed { index, activityClass ->
            application.packageManager.setComponentEnabledSetting(
                ComponentName(application, activityClass),
                if (index == target) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                },
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
