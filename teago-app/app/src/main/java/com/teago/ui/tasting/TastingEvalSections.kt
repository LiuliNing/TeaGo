package com.teago.ui.tasting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.teago.domain.BrewVessel
import com.teago.domain.GbFactorScores
import com.teago.ui.components.TeaGoCircleSlider
import com.teago.ui.components.TeaGoIcons
import com.teago.ui.components.TeaMediaImage
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

/** Card 1: 干茶/汤色/叶底三态留影槽（点击直达相机，右上角极简相册图标直达相册）。 */
@Composable
fun PhotoCaptureRowCard(
    state: TastingEvalUiState,
    onCaptureCamera: (PhotoSlot) -> Unit,
    onPickGallery: (PhotoSlot) -> Unit,
    onClearPhoto: (PhotoSlot) -> Unit,
) {
    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("茶样留影", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
            Text("${state.capturedCount} / 3", style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.Outline)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PhotoSlotBox(
                label = "干茶",
                mediaRef = state.dryPhotoRef,
                onCameraClick = { onCaptureCamera(PhotoSlot.DRY) },
                onGalleryClick = { onPickGallery(PhotoSlot.DRY) },
                onClear = { onClearPhoto(PhotoSlot.DRY) },
                modifier = Modifier.weight(1f),
            )
            PhotoSlotBox(
                label = "汤色",
                mediaRef = state.liquorPhotoRef,
                onCameraClick = { onCaptureCamera(PhotoSlot.LIQUOR) },
                onGalleryClick = { onPickGallery(PhotoSlot.LIQUOR) },
                onClear = { onClearPhoto(PhotoSlot.LIQUOR) },
                modifier = Modifier.weight(1f),
            )
            PhotoSlotBox(
                label = "叶底",
                mediaRef = state.leafPhotoRef,
                onCameraClick = { onCaptureCamera(PhotoSlot.LEAF) },
                onGalleryClick = { onPickGallery(PhotoSlot.LEAF) },
                onClear = { onClearPhoto(PhotoSlot.LEAF) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PhotoSlotBox(
    label: String,
    mediaRef: String?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .clickable(onClick = onCameraClick),
        color = TeaGoColors.SurfaceLow,
        shape = RoundedCornerShape(TeaGoRadii.Control),
        border = BorderStroke(1.dp, if (mediaRef != null) TeaGoColors.PrimaryContainer else TeaGoColors.OutlineVariant),
    ) {
        if (mediaRef != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                TeaMediaImage(mediaRef = mediaRef, contentDescription = label, cornerRadius = TeaGoRadii.Control, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = onGalleryClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(TeaGoIcons.Gallery, contentDescription = "相册替换", tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(TeaGoIcons.Close, contentDescription = "清除", tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(TeaGoIcons.CameraAdd, contentDescription = label, tint = TeaGoColors.PrimaryContainer, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("+ $label", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
                }
                Surface(
                    color = TeaGoColors.SurfaceCard,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, TeaGoColors.Border),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(24.dp)
                        .clickable(onClick = onGalleryClick),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(TeaGoIcons.Gallery, contentDescription = "从相册选$label", tint = TeaGoColors.TextSecondary, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

/** Card 2: 冲泡器具与参数卡片。 */
@Composable
fun BrewParamsCard(
    state: TastingEvalUiState,
    onSelectVessel: (BrewVessel) -> Unit,
    onLeafGramsChange: (String) -> Unit,
    onWaterTempChange: (String) -> Unit,
    onVolumeChange: (String) -> Unit,
) {
    EvalCard {
        Text("冲泡器具与参数", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TeaGoColors.TextSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrewVessel.entries.forEach { vessel ->
                val active = state.vessel == vessel
                Surface(
                    color = if (active) TeaGoColors.PrimaryTint else TeaGoColors.SurfaceContainer,
                    shape = RoundedCornerShape(50),
                    border = if (active) BorderStroke(1.dp, TeaGoColors.PrimaryContainer.copy(alpha = 0.35f)) else null,
                    modifier = Modifier.clickable { onSelectVessel(vessel) },
                ) {
                    Text(
                        text = vessel.label,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) TeaGoColors.Primary else TeaGoColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniParamField("投茶(g)", state.leafGramsText, onLeafGramsChange, Modifier.weight(1f))
            MiniParamField("水温(℃)", state.waterTempText, onWaterTempChange, Modifier.weight(1f))
            MiniParamField("容量(ml)", state.volumeMlText, onVolumeChange, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniParamField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        label = { Text(label, fontSize = 11.sp) },
        textStyle = TeaGoTypographyTokens.MonoTabular.copy(fontSize = 13.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(TeaGoRadii.Control),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TeaGoColors.SurfaceCard,
            unfocusedContainerColor = TeaGoColors.SurfaceLow,
            focusedBorderColor = TeaGoColors.PrimaryContainer,
            unfocusedBorderColor = TeaGoColors.Border,
        ),
        modifier = modifier,
    )
}

/** Card 3: 国标五因子滑块卡片（圆点式滑块）。 */
@Composable
fun GbFactorsCard(
    state: TastingEvalUiState,
    onUpdateFactor: ((GbFactorScores) -> GbFactorScores) -> Unit,
) {
    val w = state.weights
    val fs = state.factorScores
    EvalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(TeaGoColors.PrimaryContainer))
                Text("国标五因子审评", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
            }
            Surface(color = TeaGoColors.PrimaryTint, shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "GB/T 23776",
                    style = TeaGoTypographyTokens.MonoTabular,
                    fontSize = 11.sp,
                    color = TeaGoColors.PrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        GbFactorSlider("外形", w.shapePct, fs.shape) { v -> onUpdateFactor { it.copy(shape = v) } }
        GbFactorSlider("汤色", w.liquorColorPct, fs.liquorColor) { v -> onUpdateFactor { it.copy(liquorColor = v) } }
        GbFactorSlider("香气", w.aromaPct, fs.aroma) { v -> onUpdateFactor { it.copy(aroma = v) } }
        GbFactorSlider("滋味", w.tastePct, fs.taste) { v -> onUpdateFactor { it.copy(taste = v) } }
        GbFactorSlider("叶底", w.infusedLeafPct, fs.infusedLeaf) { v -> onUpdateFactor { it.copy(infusedLeaf = v) } }
    }
}

@Composable
private fun GbFactorSlider(label: String, weightPct: Int, value: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$label ×$weightPct%", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextPrimary)
            Text(value.toString(), style = TeaGoTypographyTokens.MonoTabular, fontSize = 13.sp, color = TeaGoColors.Primary)
        }
        TeaGoCircleSlider(
            value = value,
            onValueChange = onChange,
            valueRange = 60..100,
            activeColor = TeaGoColors.PrimaryContainer,
        )
    }
}

@Composable
fun EvalCard(content: @Composable () -> Unit) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}
