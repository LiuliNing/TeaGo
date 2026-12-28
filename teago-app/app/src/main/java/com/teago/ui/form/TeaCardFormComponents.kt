package com.teago.ui.form

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import com.teago.ui.theme.TeaGoColors
import com.teago.ui.theme.TeaGoRadii
import com.teago.ui.theme.TeaGoTypographyTokens

@Composable
fun FormSectionCard(
    title: String,
    number: String,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        color = TeaGoColors.SurfaceCard,
        shape = RoundedCornerShape(TeaGoRadii.Card),
        border = BorderStroke(1.dp, TeaGoColors.Border),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 5.dp, height = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TeaGoColors.TextPrimary)
                }
                Text(number, style = TeaGoTypographyTokens.MonoTabular, fontSize = 11.sp, color = TeaGoColors.TextMuted)
            }
            content()
        }
    }
}

@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isError: Boolean = false,
    supportingText: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TeaGoColors.TextSecondary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            isError = isError,
            placeholder = { Text(placeholder, fontSize = 13.sp, color = TeaGoColors.TextMuted.copy(alpha = 0.65f)) },
            supportingText = supportingText?.let { msg -> { Text(msg, fontSize = 11.sp) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(TeaGoRadii.Control),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TeaGoColors.SurfaceCard,
                unfocusedContainerColor = TeaGoColors.SurfaceLow,
                focusedBorderColor = TeaGoColors.PrimaryContainer,
                unfocusedBorderColor = TeaGoColors.Border,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
