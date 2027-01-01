package org.bakasu.bakasu.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import org.bakasu.bakasu.R

enum class LauncherIcon(
    @param:StringRes val label: Int,
    @param:DrawableRes val preview: Int,
) {
    Smile(R.string.launcher_icon_name_0, R.drawable.ic_launcher_preview_0),
    Happy(R.string.launcher_icon_name_1, R.drawable.ic_launcher_preview_1),
    Pout(R.string.launcher_icon_name_2, R.drawable.ic_launcher_preview_2),
    Grumpy(R.string.launcher_icon_name_3, R.drawable.ic_launcher_preview_3),
    HugKnees(R.string.launcher_icon_name_4, R.drawable.ic_launcher_preview_4),
    Laugh(R.string.launcher_icon_name_5, R.drawable.ic_launcher_preview_5),
    Shocked(R.string.launcher_icon_name_6, R.drawable.ic_launcher_preview_6),
    Sparkle(R.string.launcher_icon_name_7, R.drawable.ic_launcher_preview_7),
    SideGlance(R.string.launcher_icon_name_8, R.drawable.ic_launcher_preview_8),
    Scared(R.string.launcher_icon_name_9, R.drawable.ic_launcher_preview_9),
    Angry(R.string.launcher_icon_name_10, R.drawable.ic_launcher_preview_10),
    Wink(R.string.launcher_icon_name_11, R.drawable.ic_launcher_preview_11),
}
