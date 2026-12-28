package cn.campora.app.school.bupt.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import cn.campora.app.design.*
import cn.campora.app.feature.home.MapLightbox
import cn.campora.app.feature.home.Page
import cn.campora.app.feature.home.campusName
import cn.campora.app.school.bupt.BuptSchoolProvider
import org.json.JSONObject

private val MapPine = Color(0xFF0E4F43)
private val MapJadeSoft = Color(0xFFE6F0ED)
private val MapHairline = Color(0x141C1C1E)

@Composable
internal fun CampusMap(
    @Suppress("UNUSED_PARAMETER") ref: JSONObject,
    campus: String
) {
    val initialCampus = if (campus == "xitucheng") "xitucheng" else "shahe"
    var selectedCampus by rememberSaveable(initialCampus) { mutableStateOf(initialCampus) }
    var viewing by rememberSaveable(selectedCampus) { mutableStateOf(false) }

    val isXitucheng = selectedCampus == "xitucheng"
    val asset = if (isXitucheng) "school/bupt/map_xitucheng.webp" else "school/bupt/map_shahe.webp"
    val title = campusName(BuptSchoolProvider, selectedCampus) + "地图"
    val aspectRatio = if (isXitucheng) 0.72f else 0.96f
    val sourceMeta = if (isXitucheng) "北邮人团队出品 · 2026.08" else "手绘示意参考图 · 2026年10月"

    Page(verticalSpacing = CampusSpacing.cardGap) {
        item(key = "map-campus-switch") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CampusShapes.pill)
                    .background(CampusPalette.lightControl)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MapCampusTab(
                    label = "沙河校区",
                    selected = !isXitucheng,
                    modifier = Modifier.weight(1f)
                ) { selectedCampus = "shahe" }
                MapCampusTab(
                    label = "西土城校区",
                    selected = isXitucheng,
                    modifier = Modifier.weight(1f)
                ) { selectedCampus = "xitucheng" }
            }
        }

        item(key = "map-card") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .campusShadow(CampusElevation.Content, CampusShapes.contentCardRadius, strength = 0.75f)
                    .clip(CampusShapes.contentCard)
                    .background(Color.White)
                    .border(0.6.dp, MapHairline, CampusShapes.contentCard)
                    .campusClickable(role = Role.Button) { viewing = true }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .background(Color.White)
                        .padding(8.dp)
                ) {
                    AsyncImage(
                        model = "file:///android_asset/$asset",
                        contentDescription = "放大查看$title",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        "查看原图",
                        style = CampusTypography.badge.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(CampusShapes.pill)
                            .background(MapPine.copy(alpha = 0.92f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.6.dp)
                        .background(MapHairline)
                )

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        style = CampusTypography.listTitleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        sourceMeta,
                        style = CampusTypography.caption.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = CampusPalette.lightMuted
                    )
                }
            }
        }

        item(key = "map-note") {
            CampusHintNote("离线地图仅供校区方位参考，建筑与道路变化请以校内现场标识为准。点击地图可双指缩放查看高清原图。")
        }
    }

    if (viewing) MapLightbox(asset, title) { viewing = false }
}

@Composable
private fun MapCampusTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Text(
        text = label,
        style = CampusTypography.secondaryBody.copy(
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        ),
        color = if (selected) MapPine else CampusPalette.lightMuted,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(CampusShapes.pill)
            .background(if (selected) Color.White else Color.Transparent)
            .then(
                if (selected) Modifier.border(0.5.dp, MapHairline, CampusShapes.pill)
                else Modifier
            )
            .campusClickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp)
    )
}
