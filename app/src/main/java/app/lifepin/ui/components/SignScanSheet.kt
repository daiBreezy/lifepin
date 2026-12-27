package app.lifepin.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.lifepin.R
import app.lifepin.domain.ParkingSpot
import app.lifepin.ui.SignScan
import app.lifepin.ui.theme.LifePinTheme

/** ข้อความโน้ตจากชั้น/โซนที่อ่านได้ เช่น "จอดรถชั้น B2 โซน C" คืน "" ถ้าอ่านไม่ได้ทั้งคู่ */
@Composable
fun parkingNote(spot: ParkingSpot?): String {
    val floor = spot?.floor
    val zone = spot?.zone
    return when {
        floor == "Roof" && zone != null -> stringResource(R.string.parking_roof_zone, zone)
        floor == "Roof" -> stringResource(R.string.parking_roof)
        floor != null && zone != null -> stringResource(R.string.parking_floor_zone, floor, zone)
        floor != null -> stringResource(R.string.parking_floor, floor)
        zone != null -> stringResource(R.string.parking_zone, zone)
        else -> ""
    }
}

/** แผ่นตรวจข้อความที่อ่านจากป้ายที่จอดรถ แก้ได้ก่อนบันทึกเป็นโน้ตใหม่ (แนบรูปป้ายไว้ด้วย) */
@Composable
fun SignScanSheet(
    scan: SignScan,
    onPickPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val c = LifePinTheme.colors
    BottomSheet(stringResource(R.string.sign_scan_title), onDismiss) {
        if (scan.reading) {
            Text(stringResource(R.string.sign_scan_reading), style = MaterialTheme.typography.bodyMedium, color = c.muted)
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.End) {
                PillButton(stringResource(R.string.action_cancel), onClick = onDismiss)
            }
        } else {
            ScanResult(scan, onPickPhoto, onDismiss, onSave)
        }
    }
}

@Composable
private fun ScanResult(scan: SignScan, onPickPhoto: () -> Unit, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val c = LifePinTheme.colors
    run {
        val suggested = parkingNote(scan.spot)
        var text by remember(scan.photo) { mutableStateOf(suggested) }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(stringResource(R.string.sign_scan_hint)) },
            modifier = Modifier.fillMaxWidth(),
        )
        val note = when {
            scan.raw.isEmpty() -> R.string.sign_scan_failed
            scan.spot?.isEmpty != false -> R.string.sign_scan_none
            else -> null
        }
        if (note != null) {
            Text(stringResource(note), style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(top = 10.dp))
        }
        if (scan.raw.isNotEmpty()) {
            Text(
                stringResource(R.string.sign_scan_raw),
                style = MaterialTheme.typography.labelLarge,
                color = c.muted,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                scan.raw.take(400),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            TextButton(onClick = { text = scan.raw.lines().joinToString(" ").trim() }) {
                Text(stringResource(R.string.sign_scan_use_raw))
            }
        }
        TextButton(onClick = onPickPhoto, modifier = Modifier.padding(top = 4.dp)) { Text(stringResource(R.string.sign_scan_pick)) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            PillButton(stringResource(R.string.action_cancel), onClick = onDismiss)
            PillButton(stringResource(R.string.action_save), filled = c.accent, textColor = c.onAccent) {
                if (text.isNotBlank()) onSave(text.trim())
            }
        }
    }
}
