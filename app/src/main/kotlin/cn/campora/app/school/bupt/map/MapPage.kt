package cn.campora.app.school.bupt.map

import cn.campora.app.school.bupt.BuptSchoolProvider

import cn.campora.app.feature.home.*

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import cn.campora.app.data.objects
import cn.campora.app.data.text
import cn.campora.app.design.*

@Composable internal fun CampusMap(ref: JSONObject, campus: String) {
    var viewing by rememberSaveable(campus) { mutableStateOf(false) }
    val asset = if (campus == "xitucheng") "school/bupt/map_xitucheng.jpg" else "school/bupt/map_shahe.png"
    val title = campusName(BuptSchoolProvider, campus) + "地图"
    Page {
        item { Heading("校园地图", campusName(BuptSchoolProvider, campus) + " · 点击查看原图") }
        item {
            AsyncImage(
                model = "file:///android_asset/$asset",
                contentDescription = "放大查看$title",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().height(360.dp)
                    .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                    .campusClickable(role = Role.Button) { viewing = true }
            )
        }
        val places = ref.optJSONArray("places").objects().filter { it.text("campus") == campus }
        if (places.isNotEmpty()) item {
            Panel {
                places.forEachIndexed { idx, place ->
                    if (idx > 0) PanelDivider()
                    Line(place.text("name"), place.text("description"))
                }
            }
        }
    }
    if (viewing) MapLightbox(asset, title) { viewing = false }
}
