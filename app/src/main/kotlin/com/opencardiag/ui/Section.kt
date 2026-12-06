package com.opencardiag.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import com.opencardiag.R

/** The app's top-level sections. */
enum class Section(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
) {
    DIAGNOSTICS(R.string.section_diagnostics, R.drawable.ic_dashboard),
    SERVICES(R.string.section_services, R.drawable.ic_build),
    SETTINGS(R.string.section_settings, R.drawable.ic_settings),
}

/** Insets a section draws itself: the root's bar or rail already takes care of the bottom. */
val SectionInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
