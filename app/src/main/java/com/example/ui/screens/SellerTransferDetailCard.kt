package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.formatDmySlash
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.round

private val TransferNavy = Color(0xFF00147A)
private val TransferNavyDark = Color(0xFF000E5C)
private val TransferGrayBadge = Color(0xFFF1F5F9)
private val TransferBlueBadge = Color(0xFFE0F2FE)
private val TransferGreenBadge = Color(0xFFDCFCE7)
private val TransferRedBadge = Color(0xFFFEE2E2)
private val TransferBtnBlue = Color(0xFF00147A)
private val TransferBtnOrange = Color(0xFFD97706)
private val TransferBtnGreen = Color(0xFF16A34A)
private val TransferBtnRed = Color(0xFFDC2626)
private val TransferBtnGray = Color(0xFF64748B)
private val TransferRowBorder = Color(0xFFE2E8F0)

private fun arabicDayName(iso: String): String {
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return ""
        SimpleDateFormat("EEEE", Locale("ar", "YE")).format(parsed)
    }.getOrDefault("")
}

private fun cleanNum(v: Double): String {
    if (v == 0.0) return "0"
    return if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
}

@Composable
fun SellerTransferRedesign(
    customer: Account,
    group: DayGroup,
    store: YafaceStore,
    money: (Double) -> String,
    onPrint: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val result = remember(store, customer, group) {
        StoreRepository.calcSellerTransfer(store, customer, group)
    }

    var isEditing by remember(customer.id, group.id) { mutableStateOf(true) }
    var confirmClear by remember { mutableStateOf(false) }

    var oldPriceStr by remember(customer.id, group.id, result.transfer.oldPrice) {
        mutableStateOf(if (result.transfer.oldPrice == 0.0) "" else cleanNum(result.transfer.oldPrice))
    }
    var newPriceStr by remember(customer.id, group.id, result.transfer.newPrice) {
        mutableStateOf(if (result.transfer.newPrice == 0.0) "" else cleanNum(result.transfer.newPrice))
    }
    var rentRadaStr by remember(customer.id, group.id, result.transfer.rentRada) {
        mutableStateOf(if (result.transfer.rentRada == 0.0) "" else cleanNum(result.transfer.rentRada))
    }
    var rentShipStr by remember(customer.id, group.id, result.transfer.rentShip) {
        mutableStateOf(if (result.transfer.rentShip == 0.0) "" else cleanNum(result.transfer.rentShip))
    }
    var weeklySaleStr by remember(customer.id, group.id, result.transfer.weeklySale) {
        mutableStateOf(if (result.transfer.weeklySale == 0.0) "" else cleanNum(result.transfer.weeklySale))
    }

    // Live-computed values mirroring calcSellerTransfer exact formulas
    val oldPrice = oldPriceStr.toDoubleOrNull() ?: 0.0
    val newPrice = newPriceStr.toDoubleOrNull() ?: 0.0
    val rentRada = rentRadaStr.toDoubleOrNull() ?: 0.0
    val rentShip = rentShipStr.toDoubleOrNull() ?: 0.0
    val weeklySale = weeklySaleStr.toDoubleOrNull() ?: 0.0

    val oldTotal = result.oldTotal
    val saudiAmount = if (oldPrice > 0.0) round((oldTotal / oldPrice) * 100.0) / 100.0 else 0.0
    val newBuyTotal = round((if (oldPrice > 0.0) (oldTotal / oldPrice) else 0.0) * newPrice * 100.0) / 100.0
    val totalWithExp = round((newBuyTotal + rentRada + rentShip) * 100.0) / 100.0
    val diff = round((weeklySale - totalWithExp) * 100.0) / 100.0
    val sumBuy = round2(result.dayRows.sumOf { it.buy })
    val sumExp = round2(result.dayRows.sumOf { it.exp })

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 2 Date cards: من تاريخ | إلى تاريخ
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TransferDateCard("من تاريخ", formatDmySlash(group.start), Modifier.weight(1f))
            TransferDateCard("إلى تاريخ", formatDmySlash(group.end), Modifier.weight(1f))
        }

        // Section 1: تفاصيل الأسبوع
        TransferSectionPill("تفاصيل الأسبوع")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, TransferRowBorder),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Navy table header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TransferNavy)
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransferTh("اليوم / التاريخ", Modifier.weight(1.25f))
                    TransferTh("عدد الحبة", Modifier.weight(0.85f))
                    TransferTh("سعر الشراء", Modifier.weight(1f))
                    TransferTh("خرج رداع", Modifier.weight(0.9f))
                    TransferTh("إجمالي الشراء", Modifier.weight(1.05f))
                }

                // Daily rows
                result.dayRows.forEachIndexed { idx, row ->
                    val rowTot = round2(row.buy + row.exp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (idx % 2 == 1) Color(0xFFFAFBFD) else Color.White)
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1.25f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = arabicDayName(row.date).ifBlank { "يوم" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF64748B),
                                maxLines = 1
                            )
                            Text(
                                text = formatDmySlash(row.date),
                                fontSize = 10.5.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1
                            )
                        }
                        TransferTd(if (row.qty == 0.0) "" else StoreRepository.fmt(row.qty), Modifier.weight(0.85f))
                        TransferTd(if (row.buy == 0.0) "" else StoreRepository.fmt(row.buy), Modifier.weight(1f))
                        TransferTd(if (row.exp == 0.0) "" else StoreRepository.fmt(row.exp), Modifier.weight(0.9f))
                        TransferTd(if (rowTot == 0.0) "" else StoreRepository.fmt(rowTot), Modifier.weight(1.05f), bold = true)
                    }
                    HorizontalDivider(color = Color(0xFFEDF2F7), thickness = 0.8.dp)
                }

                // Footer row: الجملة
                HorizontalDivider(color = TransferNavyDark, thickness = 1.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9))
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransferTd("الجملة", Modifier.weight(1.25f), bold = true, color = Color(0xFF0F172A))
                    TransferTd(cleanNum(result.qty), Modifier.weight(0.85f), bold = true, color = Color(0xFF0F172A))
                    TransferTd(cleanNum(sumBuy), Modifier.weight(1f), bold = true, color = Color(0xFF0F172A))
                    TransferTd(cleanNum(sumExp), Modifier.weight(0.9f), bold = true, color = Color(0xFF0F172A))
                    TransferTd(cleanNum(oldTotal), Modifier.weight(1.05f), bold = true, color = TransferNavy)
                }
            }
        }

        // Section 2: تحويل الشراء جديد
        TransferSectionPill("تحويل الشراء جديد")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, TransferRowBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TransferCalcRow("مبلغ الشراء قديم (جملة الأيام)", money(oldTotal), TransferGrayBadge, Color(0xFF0F172A))
                HorizontalDivider(color = TransferRowBorder)
                TransferInputRow("سعر السعودي القديم", oldPriceStr, isEditing) { oldPriceStr = it }
                HorizontalDivider(color = TransferRowBorder)
                TransferCalcRow("الشراء قديم = مبلغ سعودي على صرف رداع", cleanNum(saudiAmount), TransferBlueBadge, Color(0xFF0C4A6E))
                HorizontalDivider(color = TransferRowBorder)
                TransferInputRow("سعر شراء السعودي جديد", newPriceStr, isEditing) { newPriceStr = it }
                HorizontalDivider(color = TransferRowBorder)
                TransferCalcRow("الشراء قديم = الشراء جديد", cleanNum(newBuyTotal), TransferGreenBadge, Color(0xFF14532D), isLast = true)
            }
        }

        // Section 3: التفصيل النهائي
        TransferSectionPill("التفصيل النهائي")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, TransferRowBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TransferCalcRow("إجمالي الشراء جديد", cleanNum(newBuyTotal), TransferGrayBadge, Color(0xFF0F172A))
                HorizontalDivider(color = TransferRowBorder)
                TransferInputRow("خرج إجار رداع جديد", rentRadaStr, isEditing) { rentRadaStr = it }
                HorizontalDivider(color = TransferRowBorder)
                TransferInputRow("خرج إجار شحن جديد", rentShipStr, isEditing) { rentShipStr = it }
                HorizontalDivider(color = TransferRowBorder)
                TransferCalcRow("إجمالي الشراء مع الخرج جديد", cleanNum(totalWithExp), TransferRedBadge, Color(0xFF7F1D1D))
                HorizontalDivider(color = TransferRowBorder)
                TransferInputRow("بيع الأسبوع المفصل شحن", weeklySaleStr, isEditing) { weeklySaleStr = it }
                HorizontalDivider(color = TransferRowBorder)
                val diffBg = when {
                    diff > 0.0 -> TransferGreenBadge
                    diff < 0.0 -> TransferRedBadge
                    else -> TransferGrayBadge
                }
                val diffFg = when {
                    diff > 0.0 -> Color(0xFF14532D)
                    diff < 0.0 -> Color(0xFF7F1D1D)
                    else -> Color(0xFF0F172A)
                }
                TransferCalcRow("الفارق", cleanNum(diff), diffBg, diffFg, isLast = true)
            }
        }

        // Bottom 5 action buttons matching screenshot 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TransferActionBtn("💾 حفظ الجدول", TransferBtnBlue, Modifier.weight(1.25f).testTag("save_transfer_inputs_button")) {
                StoreRepository.saveSellerTransferInputs(
                    customerId = customer.id,
                    groupId = group.id,
                    oldPrice = oldPrice,
                    newPrice = newPrice,
                    rentRada = rentRada,
                    rentShip = rentShip,
                    weeklySale = weeklySale
                )
                isEditing = false
                StoreRepository.showToast("تم حفظ جدول تحويل الشراء")
            }
            TransferActionBtn("✏️ تعديل", TransferBtnOrange, Modifier.weight(1f)) {
                isEditing = true
                StoreRepository.showToast("يمكنك تعديل القيم الآن")
            }
            TransferActionBtn("مشاركة", TransferBtnGreen, Modifier.weight(1f)) {
                val msg = buildString {
                    appendLine("تحويل الشراء — ${customer.name}")
                    appendLine("الفترة: ${group.name} (${formatDmySlash(group.start)} - ${formatDmySlash(group.end)})")
                    appendLine("إجمالي الشراء القديم: ${money(oldTotal)}")
                    appendLine("الشراء جديد: ${cleanNum(newBuyTotal)}")
                    appendLine("إجمالي مع الخرج: ${cleanNum(totalWithExp)}")
                    appendLine("بيع الأسبوع: ${cleanNum(weeklySale)}")
                    appendLine("الفارق: ${cleanNum(diff)}")
                }
                AndroidActions.shareText(context, "تحويل الشراء — ${customer.name}", msg)
            }
            TransferActionBtn("مسح", TransferBtnRed, Modifier.weight(0.85f)) {
                confirmClear = true
            }
            TransferActionBtn("خروج", TransferBtnGray, Modifier.weight(0.85f)) {
                onExit()
            }
        }

        Text(
            text = "يتحدث الكشف السنوي (تخصيص هذا الأسبوع) تلقائياً 📊",
            fontSize = 11.5.sp,
            color = Color(0xFF64748B),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp)
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("مسح مدخلات الجدول") },
            text = { Text("هل تريد مسح جميع المدخلات اليدوية لهذا الأسبوع؟") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = TransferBtnRed),
                    onClick = {
                        oldPriceStr = ""
                        newPriceStr = ""
                        rentRadaStr = ""
                        rentShipStr = ""
                        weeklySaleStr = ""
                        StoreRepository.clearSellerTransferInputs(customer.id, group.id)
                        isEditing = true
                        confirmClear = false
                        StoreRepository.showToast("تم مسح مدخلات الجدول")
                    }
                ) { Text("مسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun TransferDateCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, TransferRowBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
            Text(value.ifBlank { "—" }, fontSize = 13.5.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TransferSectionPill(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(TransferNavy, TransferNavyDark)))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
    }
}

@Composable
private fun TransferTh(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun TransferTd(
    text: String,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
    color: Color = Color(0xFF334155)
) {
    Text(
        text = text,
        color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontSize = 11.5.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
private fun TransferCalcRow(
    label: String,
    value: String,
    badgeBg: Color,
    badgeFg: Color,
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = Color(0xFF0F172A),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Box(
            modifier = Modifier
                .widthIn(min = 104.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                color = badgeFg,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TransferInputRow(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            color = Color(0xFF0F172A),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(end = 10.dp)
        )
        Box(
            modifier = Modifier
                .width(126.dp)
                .heightIn(min = 42.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (enabled) Color.White else Color(0xFFF8FAFC))
                .border(1.2.dp, if (enabled) Color(0xFF94A3B8) else Color(0xFFCBD5E1), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(it.toEnglishDigits()) },
                enabled = enabled,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(TransferNavy),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TransferActionBtn(
    label: String,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = bg,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
