package com.xixi.nocos.app.ui.pages

import androidx.compose.runtime.Composable
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Group
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import com.xixi.nocos.app.ui.Page
import com.xixi.nocos.app.ui.components.EntryDivider
import com.xixi.nocos.app.ui.components.EntryRow

@Composable
internal fun SettingsPage(open: (Page) -> Unit) {
    Group {
        EntryRow(Page.Appearance.title, "深浅模式、主题色与界面选项", CouiIcons.Filled.DarkLight) {
            open(Page.Appearance)
        }
        EntryDivider()
        EntryRow(
            title = Page.About.title,
            summary = "版本信息、检查更新与开源项目",
            icon = CouiIcons.Filled.Info,
            tint = if (CouiTheme.isDark) CouiColor.Night.CYAN_BLUE else CouiColor.Day.CYAN_BLUE,
        ) { open(Page.About) }
    }
}
