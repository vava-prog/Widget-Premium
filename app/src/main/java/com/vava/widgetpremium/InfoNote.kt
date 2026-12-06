package com.vava.widgetpremium

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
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

/** Dòng tên chú thích kèm ⓘ: chạm cả dòng để mở/đóng nội dung ngay tại vị trí đó (cao tối thiểu 48 dp). */
@Composable
fun InfoNote(@StringRes labelRes: Int, @StringRes textRes: Int, modifier: Modifier = Modifier) {
    var open by rememberSaveable(textRes) { mutableStateOf(false) }
    val toggle = stringResource(R.string.info_toggle)
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) { open = !open }
                .semantics { contentDescription = toggle },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(labelRes), Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = AppColors.Muted
            )
            Text("ⓘ", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.Blue)
        }
        AnimatedVisibility(open) {
            Text(stringResource(textRes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
