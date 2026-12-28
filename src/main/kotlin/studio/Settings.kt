package com.lifetracker.studio

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*

enum class SetTab(val label: String) { PHONE("Phone"), LOOK("Look") }
@Composable fun SettingsPage(st: Store, desk: Desk) = Column(Modifier.fillMaxSize()) { Row(Modifier.padding(20.dp, 14.dp), verticalAlignment = Alignment.CenterVertically) { Txt("Settings", ty.big, m = Modifier.width(170.dp)); Tabs(SetTab.entries, desk.settings, { it.label }) { desk.settings = it } }
    when (desk.settings) { SetTab.PHONE -> desk.link?.let { PhonePage(st, it) }; SetTab.LOOK -> LookPage(st, desk) } }
