package cn.campora.app.feature.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.campora.app.data.CampusViewModel
import cn.campora.app.design.*
import cn.campora.app.school.AccountCard

@Composable
internal fun GeneralSettings(
    hapticsEnabled: Boolean,
    usageStatsEnabled: Boolean,
    channelCount: Int,
    vm: CampusViewModel,
    panel: Color,
    outline: Color,
    ink: Color,
    muted: Color,
    openSection: (String) -> Unit
) {
    AccountCard(panel,outline) {
        Row(Modifier.fillMaxWidth().settingsRowHeight()
            .toggleable(value=hapticsEnabled,role=Role.Switch,interactionSource=rememberCampusPressSource(),
                indication=LocalIndication.current,onValueChange={vm.haptics(it)})
            .padding(horizontal=SettingsCapsule.horizontal,vertical=SettingsCapsule.vertical),
            verticalAlignment=Alignment.CenterVertically) {
            Text("触觉反馈",Modifier.weight(1f),fontSize=16.sp,color=ink)
            CampusToggle(hapticsEnabled)
        }
        SettingsCapsuleDivider()
        Row(Modifier.fillMaxWidth().settingsRowHeight(large=true)
            .toggleable(value=usageStatsEnabled,role=Role.Switch,interactionSource=rememberCampusPressSource(),
                indication=LocalIndication.current,onValueChange={vm.setUsageStatsEnabled(it)})
            .padding(horizontal=SettingsCapsule.horizontal,vertical=SettingsCapsule.vertical),
            verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end=12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text("参与匿名使用统计",fontSize=16.sp,color=ink)
                Text("仅匿名统计版本、功能频次与崩溃，不含学号或密码",fontSize=12.5.sp,lineHeight=17.sp,color=muted)
            }
            CampusToggle(usageStatsEnabled)
        }
        if (channelCount > 0) {
            SettingsCapsuleDivider()
            Row(Modifier.fillMaxWidth().settingsRowHeight().campusClickable { openSection("日常频道") }
                .padding(horizontal=SettingsCapsule.horizontal,vertical=SettingsCapsule.vertical),
                verticalAlignment=Alignment.CenterVertically) {
                Text("日常频道",Modifier.weight(1f),fontSize=16.sp,color=ink)
                Text("${channelCount} 个频道",fontSize=14.sp,color=muted)
                Spacer(Modifier.width(7.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight,"进入",tint=muted,modifier=Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun AppearanceSettings(
    design: CampusDesignTheme, aiButtonSide: String, vm: CampusViewModel,
    panel: Color, outline: Color, ink: Color, muted: Color
) {
    var applyingTheme by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Capsule 1: Tab bar style
        AccountCard(panel, outline) {
            GeneralChoiceRow("标签栏", design.id,
                CampusDesignTheme.entries.map { it.id to it.label },
                ink, muted, onSelect = { id ->
                    val next = CampusDesignTheme.fromId(id)
                    if (!applyingTheme && next != design) {
                        applyingTheme = true
                        vm.setDesignTheme(next, onSaved = { applyingTheme = false }, onFailure = { applyingTheme = false })
                    }
                })
        }
        // Capsule 2: Independent floating AI button side (Classic & Liquid Glass)
        AccountCard(panel, outline) {
            Row(
                Modifier.fillMaxWidth().height(SettingsCapsule.smallHeight)
                    .padding(horizontal = SettingsCapsule.horizontal),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AI 助手位置",
                    Modifier.weight(1f),
                    fontSize = 16.sp,
                    color = ink
                )
                CampusSegmentedControl(
                    options = listOf("left" to "左侧", "right" to "右侧"),
                    selectedOption = aiButtonSide,
                    modifier = Modifier.width(116.dp),
                    height = 34.dp,
                    onSelect = { vm.setAiButtonSide(it) }
                )
            }
        }
    }
}
