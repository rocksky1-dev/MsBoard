package com.rocksky.msboard.ui.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects

private data class CountryMapSpec(
    val name: String,
    val region: String,
    @DrawableRes val drawableRes: Int
)

private data class IndiaStateMapSpec(
    val name: String,
    val capital: String,
    @DrawableRes val drawableRes: Int
)

private val COUNTRY_MAPS = listOf(
    CountryMapSpec("India", "South Asia", R.drawable.map_india),
    CountryMapSpec("China", "East Asia", R.drawable.map_china),
    CountryMapSpec("Russia", "Eurasia", R.drawable.map_russia),
    CountryMapSpec("Bangladesh", "South Asia", R.drawable.map_bangladesh),
    CountryMapSpec("Nepal", "South Asia", R.drawable.map_nepal),
    CountryMapSpec("Pakistan", "South Asia", R.drawable.map_pakistan),
    CountryMapSpec("Sri Lanka", "South Asia", R.drawable.map_sri_lanka),
    CountryMapSpec("Bhutan", "South Asia", R.drawable.map_bhutan),
    CountryMapSpec("United States", "North America", R.drawable.map_united_states),
    CountryMapSpec("United Kingdom", "Europe", R.drawable.map_united_kingdom),
    CountryMapSpec("Japan", "East Asia", R.drawable.map_japan),
    CountryMapSpec("Australia", "Oceania", R.drawable.map_australia),
    CountryMapSpec("France", "Europe", R.drawable.map_france),
    CountryMapSpec("Germany", "Europe", R.drawable.map_germany),
    CountryMapSpec("Brazil", "South America", R.drawable.map_brazil),
    CountryMapSpec("Saudi Arabia", "Middle East", R.drawable.map_saudi_arabia)
)

private val INDIA_STATE_MAPS = listOf(
    IndiaStateMapSpec("Andhra Pradesh", "Amaravati", R.drawable.state_andhra_pradesh),
    IndiaStateMapSpec("Arunachal Pradesh", "Itanagar", R.drawable.state_arunachal_pradesh),
    IndiaStateMapSpec("Assam", "Dispur", R.drawable.state_assam),
    IndiaStateMapSpec("Bihar", "Patna", R.drawable.state_bihar),
    IndiaStateMapSpec("Chhattisgarh", "Raipur", R.drawable.state_chhattisgarh),
    IndiaStateMapSpec("Goa", "Panaji", R.drawable.state_goa),
    IndiaStateMapSpec("Gujarat", "Gandhinagar", R.drawable.state_gujarat),
    IndiaStateMapSpec("Haryana", "Chandigarh", R.drawable.state_haryana),
    IndiaStateMapSpec("Himachal Pradesh", "Shimla", R.drawable.state_himachal_pradesh),
    IndiaStateMapSpec("Jharkhand", "Ranchi", R.drawable.state_jharkhand),
    IndiaStateMapSpec("Karnataka", "Bengaluru", R.drawable.state_karnataka),
    IndiaStateMapSpec("Kerala", "Thiruvananthapuram", R.drawable.state_kerala),
    IndiaStateMapSpec("Madhya Pradesh", "Bhopal", R.drawable.state_madhya_pradesh),
    IndiaStateMapSpec("Maharashtra", "Mumbai", R.drawable.state_maharashtra),
    IndiaStateMapSpec("Manipur", "Imphal", R.drawable.state_manipur),
    IndiaStateMapSpec("Meghalaya", "Shillong", R.drawable.state_meghalaya),
    IndiaStateMapSpec("Mizoram", "Aizawl", R.drawable.state_mizoram),
    IndiaStateMapSpec("Nagaland", "Kohima", R.drawable.state_nagaland),
    IndiaStateMapSpec("Odisha", "Bhubaneswar", R.drawable.state_odisha),
    IndiaStateMapSpec("Punjab", "Chandigarh", R.drawable.state_punjab),
    IndiaStateMapSpec("Rajasthan", "Jaipur", R.drawable.state_rajasthan),
    IndiaStateMapSpec("Sikkim", "Gangtok", R.drawable.state_sikkim),
    IndiaStateMapSpec("Tamil Nadu", "Chennai", R.drawable.state_tamil_nadu),
    IndiaStateMapSpec("Telangana", "Hyderabad", R.drawable.state_telangana),
    IndiaStateMapSpec("Tripura", "Agartala", R.drawable.state_tripura),
    IndiaStateMapSpec("Uttar Pradesh", "Lucknow", R.drawable.state_uttar_pradesh),
    IndiaStateMapSpec("Uttarakhand", "Dehradun", R.drawable.state_uttarakhand),
    IndiaStateMapSpec("West Bengal", "Kolkata", R.drawable.state_west_bengal)
)

private fun decodeMapBitmap(context: Context, @DrawableRes resId: Int): Bitmap? {
    val opts = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeResource(context.resources, resId, opts)
}

@Composable
fun MapsToolWindow(
    onAttachMapToBoard: (String, Bitmap) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var showIndiaStatesGrid by remember { mutableStateOf(false) }
    var showIndiaChoicePopup by remember { mutableStateOf(false) }

    DraggableToolWindow(
        title = if (showIndiaStatesGrid) "Indian States (${INDIA_STATE_MAPS.size})" else "Country Maps (${COUNTRY_MAPS.size})",
        width = 480.dp,
        height = 415.dp,
        initialX = 120f,
        initialY = 24f,
        headerIcon = { MapsPinBlueIcon(20.dp) },
        onClose = onClose,
        headerExtra = {
            if (showIndiaStatesGrid) {
                Text(
                    text = "← Countries",
                    color = Color(0xFF1D4ED8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFDBEAFE))
                        .clickable {
                            SoundEffects.playClick()
                            showIndiaStatesGrid = false
                        }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            } else {
                Text(
                    text = "Tap map to attach",
                    color = Color(0xFF1D4ED8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFDBEAFE))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showIndiaStatesGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(INDIA_STATE_MAPS) { stateSpec ->
                        Column(
                            modifier = Modifier
                                .height(114.dp)
                                .shadow(3.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5FF))))
                                .border(1.1.dp, Color(0xFFBFDBFE), RoundedCornerShape(14.dp))
                                .clickable {
                                    SoundEffects.playScore()
                                    decodeMapBitmap(context, stateSpec.drawableRes)?.let { bmp ->
                                        onAttachMapToBoard("${stateSpec.name} (${stateSpec.capital})", bmp)
                                    }
                                }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFE0F2FE))
                                    .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(9.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = stateSpec.drawableRes),
                                    contentDescription = "${stateSpec.name} Map",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stateSpec.name,
                                color = Color(0xFF0F172A),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stateSpec.capital,
                                color = Color(0xFF2563EB),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(COUNTRY_MAPS) { spec ->
                        Column(
                            modifier = Modifier
                                .height(106.dp)
                                .shadow(3.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5FF))))
                                .border(1.1.dp, Color(0xFFBFDBFE), RoundedCornerShape(14.dp))
                                .clickable {
                                    if (spec.name == "India") {
                                        SoundEffects.playClick()
                                        showIndiaChoicePopup = true
                                    } else {
                                        SoundEffects.playScore()
                                        decodeMapBitmap(context, spec.drawableRes)?.let { bmp ->
                                            onAttachMapToBoard(spec.name, bmp)
                                        }
                                    }
                                }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFFE0F2FE))
                                    .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(9.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = spec.drawableRes),
                                    contentDescription = "${spec.name} Map",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = spec.name,
                                color = Color(0xFF0F172A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // "Open?" Popup when clicking India
            if (showIndiaChoicePopup) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x660F172A))
                        .clickable { showIndiaChoicePopup = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(300.dp)
                            .shadow(14.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFEFF6FF))))
                            .border(1.5.dp, Color(0xFF93C5FD), RoundedCornerShape(18.dp))
                            .clickable(enabled = false) {}
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.map_india),
                                contentDescription = "India Map Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Open?",
                            color = Color(0xFF0F172A),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Attach full India map or pick a state",
                            color = Color(0xFF475569),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF2563EB))
                                    .clickable {
                                        SoundEffects.playScore()
                                        showIndiaChoicePopup = false
                                        decodeMapBitmap(context, R.drawable.map_india)?.let { bmp ->
                                            onAttachMapToBoard("India", bmp)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "India Map",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFDBEAFE))
                                    .border(1.dp, Color(0xFF60A5FA), RoundedCornerShape(12.dp))
                                    .clickable {
                                        SoundEffects.playClick()
                                        showIndiaChoicePopup = false
                                        showIndiaStatesGrid = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "State (28)",
                                    color = Color(0xFF1E3A8A),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


object MapsToolHelper {
    fun findAndDecodeMap(context: android.content.Context, query: String): Pair<String, Bitmap>? {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return null
        val countryMatch = COUNTRY_MAPS.firstOrNull {
            it.name.lowercase() == q || it.name.lowercase().contains(q) || q.contains(it.name.lowercase())
        }
        if (countryMatch != null) {
            val bmp = BitmapFactory.decodeResource(context.resources, countryMatch.drawableRes)
            if (bmp != null) return countryMatch.name to bmp
        }
        val stateMatch = INDIA_STATE_MAPS.firstOrNull {
            it.name.lowercase() == q || it.capital.lowercase() == q ||
                it.name.lowercase().contains(q) || q.contains(it.name.lowercase())
        }
        if (stateMatch != null) {
            val bmp = BitmapFactory.decodeResource(context.resources, stateMatch.drawableRes)
            if (bmp != null) return "${stateMatch.name} (${stateMatch.capital})" to bmp
        }
        return null
    }
}
