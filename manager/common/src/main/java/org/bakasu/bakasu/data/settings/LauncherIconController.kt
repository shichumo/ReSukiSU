package org.bakasu.bakasu.data.settings

/** Enables exactly one launcher entry so the selected icon is the only one shown. */
interface LauncherIconController {
    fun apply(iconIndex: Int)
}
