package com.vava.widgetpremium

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Biểu tượng ⓘ: chạm để mở/đóng chú thích ngay tại vị trí đó (vùng chạm 48 dp). */
@Composable
fun InfoNote(@StringRes textRes: Int, modifier: Modifier = Modifier) {
    var open by rememberSaveable(textRes) { mutableStateOf(false) }
    val label = stringResource(R.string.info_toggle)
    Column(modifier) {
        Box(
            Modifier.size(48.dp).clickable(role = Role.Button) { open = !open }.semantics { contentDescription = label },
            contentAlignment = Alignment.CenterStart
        ) {
            Text("ⓘ", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.Blue)
        }
        AnimatedVisibility(open) {
            Text(stringResource(textRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
