package com.example.ui.screens.docdesigner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.toEnglishDigits
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

val DesignerNavy = Color(0xFF0D47A1)
val DesignerNavyDark = Color(0xFF08357A)
val DesignerLightBlueBg = Color(0xFFE3ECFA)
val DesignerBlueAccent = Color(0xFF1565C0)
val DesignerRedAccent = Color(0xFFC62828)
val DesignerBorderGray = Color(0xFFCFD8DC)

data class DocTypeOption(
    val key: String,
    val label: String,
    val subTypes: List<Pair<String, String>>
)

val DOC_TYPE_OPTIONS = listOf(
    DocTypeOption("voucher", "سند", listOf("receipt" to "سند قبض", "payment" to "سند صرف")),
    DocTypeOption("notice", "إشعار", listOf("credit_notice" to "إشعار دائن", "debit_notice" to "إشعار مدين")),
    DocTypeOption("remit", "حوالة", listOf("remit_send" to "سند إرسال حوالة", "remit_recv" to "سند إستلام حوالة")),
    DocTypeOption("invoice", "فاتورة", listOf("inv_credit" to "فاتورة آجل", "inv_cash" to "فاتورة نقد")),
    DocTypeOption("quote", "عرض / طلبية", listOf("quote_price" to "عرض سعر", "order_req" to "طلبية")),
    DocTypeOption("warehouse", "مخزني", listOf("wh_move" to "حركة مخزنية", "wh_xfer" to "تحويل مخزني")),
    DocTypeOption("ledger", "كشف حساب", listOf("ledger_all" to "كشف حساب"))
)

fun parseHexColor(hex: String, fallback: Color): Color {
    if (hex.isBlank() || hex == "auto") return fallback
    return runCatching {
        Color(android.graphics.Color.parseColor(hex.trim()))
    }.getOrDefault(fallback)
}

fun formatOneDec(value: Double): String =
    String.format(Locale.US, "%.1f", value)

fun decodeBase64Image(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    val pure = base64.substringAfter("base64,", base64)
    return runCatching {
        val bytes = Base64.decode(pure, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

fun uriToBase64Png(context: Context, uri: Uri, maxDim: Int = 520): String? {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val scale = maxDim.toFloat() / max(src.width, src.height).coerceAtLeast(1)
        val bmp = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                src,
                (src.width * scale).roundToInt().coerceAtLeast(1),
                (src.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else src
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
        "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

@Composable
fun DesignerAccordion(
    number: Int,
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (expanded) DesignerNavy.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (expanded) 2.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DesignerNavy)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = number.toString(),
                            color = DesignerNavy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = if (expanded) "طي" else "توسيع",
                    tint = Color.White
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun DesignerSectionLabel(text: String, helper: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!helper.isNullOrBlank()) {
            Text(
                text = helper,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DesignerOptionGrid(
    options: List<Pair<String, String>>,
    selected: String,
    columns: Int = 3,
    onSelect: (String) -> Unit
) {
    val rows = options.chunked(columns.coerceAtLeast(1))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (key, label) ->
                    val active = key == selected
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(key) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) DesignerNavy else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (active) DesignerNavy else DesignerBorderGray
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun DesignerStepperRow(
    label: String,
    value: Double,
    step: Double = 1.0,
    min: Double = -20.0,
    max: Double = 400.0,
    helper: String? = null,
    onChange: (Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            val next = (value - step).coerceIn(min, max)
                            onChange((next * 10.0).roundToInt() / 10.0)
                        },
                    shape = CircleShape,
                    color = DesignerLightBlueBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "إنقاص $label",
                            tint = DesignerNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = formatOneDec(value),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.widthIn(min = 42.dp),
                    textAlign = TextAlign.Center
                )
                Surface(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            val next = (value + step).coerceIn(min, max)
                            onChange((next * 10.0).roundToInt() / 10.0)
                        },
                    shape = CircleShape,
                    color = DesignerLightBlueBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "زيادة $label",
                            tint = DesignerNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        if (!helper.isNullOrBlank()) {
            Text(
                text = helper,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun DesignerSwitchRow(
    label: String,
    checked: Boolean,
    helper: String? = null,
    onChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onChange(!checked) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = DesignerNavy
                )
            )
        }
        if (!helper.isNullOrBlank()) {
            Text(
                text = helper,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun DesignerColorRow(
    label: String,
    selectedHex: String,
    palette: List<String>,
    onSelect: (String) -> Unit
) {
    var showCustom by remember { mutableStateOf(false) }
    var hexInput by remember(selectedHex) { mutableStateOf(if (selectedHex == "auto") "#0D47A1" else selectedHex) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val isAuto = selectedHex.isBlank() || selectedHex == "auto"
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect("auto") },
                shape = RoundedCornerShape(20.dp),
                color = if (isAuto) DesignerNavy else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isAuto) DesignerNavy else DesignerBorderGray)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "تلقائي",
                        color = if (isAuto) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
            palette.forEach { hex ->
                val color = parseHexColor(hex, DesignerNavy)
                val active = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (active) 3.dp else 1.dp,
                            color = if (active) DesignerNavy else Color(0xFFB0BEC5),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
        OutlinedButton(
            onClick = { showCustom = true },
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, DesignerNavy),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text("لون مخصص...", color = DesignerNavy, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showCustom) {
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("اختيار لون مخصص") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it.toEnglishDigits().trim() },
                        label = { Text("رمز اللون (مثال #0D47A1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(parseHexColor(hexInput, DesignerNavy))
                            .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val norm = if (hexInput.startsWith("#")) hexInput else "#$hexInput"
                    onSelect(norm)
                    showCustom = false
                }) { Text("تطبيق") }
            },
            dismissButton = {
                TextButton(onClick = { showCustom = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun SignaturePadDialog(
    onDismiss: () -> Unit,
    onSaveBase64: (String) -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("رسم التوقيع", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ارسم توقيعك داخل الإطار أدناه:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.5.dp, DesignerNavy, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> activeStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + change.position
                                },
                                onDragEnd = {
                                    if (activeStroke.size > 1) strokes.add(activeStroke)
                                    activeStroke = emptyList()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val all = strokes + listOf(activeStroke)
                        all.forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = path,
                                    color = Color(0xFF0D47A1),
                                    style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    strokes.clear()
                    activeStroke = emptyList()
                }) { Text("مسح") }
                Button(onClick = {
                    val bmp = Bitmap.createBitmap(480, 180, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#0D47A1")
                        strokeWidth = 5f
                        style = android.graphics.Paint.Style.STROKE
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        strokeJoin = android.graphics.Paint.Join.ROUND
                        isAntiAlias = true
                    }
                    // Scale strokes from typical dialog canvas width ~280dp onto 480x180
                    val maxX = strokes.flatten().maxOfOrNull { it.x }?.coerceAtLeast(100f) ?: 400f
                    val maxY = strokes.flatten().maxOfOrNull { it.y }?.coerceAtLeast(100f) ?: 160f
                    val sx = 440f / maxX
                    val sy = 150f / maxY
                    val s = minOf(sx, sy).coerceAtMost(1.8f)
                    strokes.forEach { pts ->
                        if (pts.size > 1) {
                            val p = android.graphics.Path()
                            p.moveTo(pts.first().x * s + 16f, pts.first().y * s + 12f)
                            for (i in 1 until pts.size) {
                                p.lineTo(pts[i].x * s + 16f, pts[i].y * s + 12f)
                            }
                            canvas.drawPath(p, paint)
                        }
                    }
                    val out = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                    onSaveBase64("data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP))
                    onDismiss()
                }) { Text("اعتماد التوقيع") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
