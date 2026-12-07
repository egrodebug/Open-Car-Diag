package com.opencardiag.ui.settings

import com.opencardiag.data.AppLanguage

/** What the Settings screen asks of its host: things that need an Activity (pickers, permissions, the language). */
data class SettingsActions(
    val onLanguage: (AppLanguage) -> Unit = {},
    val onReminders: (Boolean) -> Unit = {},
    val onOpenNotificationSettings: () -> Unit = {},
    val onExport: () -> Unit = {},
    val onImport: () -> Unit = {},
    val onEmail: () -> Unit = {},
    val onCopyEmail: () -> Unit = {},
)
