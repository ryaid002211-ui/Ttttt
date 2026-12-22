package com.example.ui.screens.docdesigner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentDesignSettings
import com.example.data.StoreSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DocumentDesignerPreview(
    design: DocumentDesignSettings,
    storeSettings: StoreSettings,
    docType: String,
    subType: String,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val activeOverride = design.customByDoc[docType]?.takeIf { it.enabled }
    val tableBorders = activeOverride?.tableBorders ?: design.tableBorders
    val borderColorMode = activeOverride?.borderColorMode ?: design.borderColorMode
    val cellShape = activeOverride?.cellShape ?: design.cellShape
    val hfStyle = activeOverride?.headerFooterStyle ?: design.headerFooterStyle
    val altShade = (activeOverride?.altRowShade ?: design.altRowShade).coerceIn(0.0, 40.0) / 100.0
    val cellDensity = activeOverride?.cellDensity ?: design.cellDensity

    val generalColor = parseHexColor(design.generalTextColor, Color(0xFF111827))
    val blueColor = parseHexColor(design.blueTextColor, DesignerNavy)
    val redColor = parseHexColor(design.redTextColor, DesignerRedAccent)
    val headerTextColor = parseHexColor(design.headerTextColorMode, Color(0xFF374151))
    val tableHeaderTextColor = parseHexColor(
        activeOverride?.headerTextColor ?: design.headerTextColor,
        if (hfStyle == "filled") Color.White else generalColor
    )
    val borderColor = when (borderColorMode) {
        "gray" -> Color(0xFF9E9E9E)
        "current" -> Color(0xFF536174)
        else -> blueColor
    }
    val cellCorner = when (cellShape) {
        "soft", "separated_rounded" -> 6.dp
        else -> 0.dp
    }
    val rowPadV = when (cellDensity) {
        "compact" -> 2.dp
        "spacious" -> 7.dp
        else -> 4.dp
    }

    val nameAr = design.nameAr.ifBlank { storeSettings.store.ifBlank { "اسم المنشأة" } }
    val addressAr = design.addressAr.ifBlank { storeSettings.address }
    val contacts = design.contactsText.ifBlank { storeSettings.phone }
    val nameEn = design.nameEn
    val addressEn = design.addressEn

    val logoBmp = remember(design.logoBase64) { decodeBase64Image(design.logoBase64) }
    val signBmp = remember(design.signatureBase64) { decodeBase64Image(design.signatureBase64) }
    val stampBmp = remember(design.stampBase64) { decodeBase64Image(design.stampBase64) }

    val baseFont = (10.0 + design.bodyFontSizeDelta * 0.5).coerceIn(8.0, 14.0)
    val nameSize = (13.0 + design.companyNameSizeDelta * 0.45).coerceIn(10.0, 20.0)
    val infoSize = (8.0 + design.infoLineSizeDelta * 0.35).coerceIn(6.5, 11.0)
    val logoDp = (40.0 + design.logoPrintSize * 1.2).coerceIn(26.0, 74.0)
    val bannerDp = (58.0 + design.logoPrintSize * 2.0).coerceIn(48.0, 110.0)

    val titleText = DOC_TYPE_OPTIONS
        .firstOrNull { it.key == docType }
        ?.subTypes
        ?.firstOrNull { it.first == subType }
        ?.second ?: "سند قبض"

    val stampDate = remember(design.showPrintDate, design.showPrintTime) {
        val now = Date()
        when {
            design.showPrintDate && design.showPrintTime ->
                SimpleDateFormat("yyyy/MM/dd  hh:mm a", Locale.US).format(now)
            design.showPrintDate -> SimpleDateFormat("yyyy/MM/dd", Locale.US).format(now)
            design.showPrintTime -> SimpleDateFormat("hh:mm a", Locale.US).format(now)
            else -> ""
        }
    }

    val frameColor = parseHexColor(design.frameColorHex, blueColor)
    val paperBg = Color.White

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(10.dp),
        color = paperBg,
        shadowElevation = 4.dp,
        border = if (design.frameEnabled) {
            BorderStroke(design.frameThickness.coerceIn(0.8, 4.0).dp, frameColor)
        } else {
            BorderStroke(1.dp, Color(0xFFD6DCE5))
        }
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Watermark
            if (design.watermarkEnabled) {
                val wmAlpha = (design.watermarkOpacity / 100.0).toFloat().coerceIn(0.03f, 0.35f)
                if (design.watermarkUseLogo && logoBmp != null) {
                    Image(
                        bitmap = logoBmp,
                        contentDescription = null,
                        modifier = Modifier
                            .size(110.dp)
                            .align(Alignment.Center)
                            .alpha(wmAlpha),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = design.watermarkText.ifBlank { nameAr },
                        color = blueColor.copy(alpha = wmAlpha),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer { rotationZ = -20f }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Header
                if (design.useFullHeaderImage && logoBmp != null) {
                    Image(
                        bitmap = logoBmp,
                        contentDescription = "الترويسة الجاهزة",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(bannerDp.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        contentScale = ContentScale.Fit
                    )
                } else if (design.showHeaderInfo) {
                    val headerBg = if (design.headerStyle == "colored_bar") blueColor.copy(alpha = 0.08f) else Color.Transparent
                    val headerBorder = when (design.headerStyle) {
                        "framed" -> BorderStroke(1.dp, blueColor)
                        else -> null
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = headerBg,
                        border = headerBorder,
                        shape = RoundedCornerShape(if (design.headerStyle == "framed") 6.dp else 0.dp)
                    ) {
                        if (design.headerStyle == "centered") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (logoBmp != null) {
                                    Image(
                                        bitmap = logoBmp,
                                        contentDescription = "الشعار",
                                        modifier = Modifier.size(logoDp.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Text(nameAr, color = blueColor, fontWeight = FontWeight.ExtraBold, fontSize = nameSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (addressAr.isNotBlank()) Text(addressAr, color = headerTextColor, fontSize = infoSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (contacts.isNotBlank()) Text(contacts.replace("\n", " • "), color = headerTextColor, fontSize = infoSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Right (RTL start): Arabic info
                                Column(
                                    modifier = Modifier.weight(1.2f),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Text(nameAr, color = blueColor, fontWeight = FontWeight.ExtraBold, fontSize = nameSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (addressAr.isNotBlank()) Text(addressAr, color = headerTextColor, fontSize = infoSize.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = (infoSize + 2).sp)
                                    if (contacts.isNotBlank()) Text(contacts, color = headerTextColor, fontSize = infoSize.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = (infoSize + 2).sp)
                                    if (design.showTaxNumber && design.taxNumber.isNotBlank()) {
                                        Text("الرقم الضريبي: ${design.taxNumber}", color = headerTextColor, fontSize = (infoSize - 0.5).sp, maxLines = 1)
                                    }
                                }
                                // Center: Logo
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (logoBmp != null) {
                                        Image(
                                            bitmap = logoBmp,
                                            contentDescription = "الشعار",
                                            modifier = Modifier.size(logoDp.dp).clip(RoundedCornerShape(4.dp)),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size((logoDp * 0.78).dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(blueColor.copy(alpha = 0.08f))
                                                .border(1.dp, blueColor.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("شعار", fontSize = 8.sp, color = blueColor, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                // Left (RTL end): English info
                                if (design.showEnglishInfo) {
                                    Column(
                                        modifier = Modifier.weight(1.2f),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        if (nameEn.isNotBlank()) Text(nameEn, color = blueColor, fontWeight = FontWeight.ExtraBold, fontSize = (nameSize - 1.0).coerceAtLeast(8.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
                                        if (addressEn.isNotBlank()) Text(addressEn, color = headerTextColor, fontSize = infoSize.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, lineHeight = (infoSize + 2).sp)
                                        if (contacts.isNotBlank()) Text(contacts, color = headerTextColor, fontSize = infoSize.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, lineHeight = (infoSize + 2).sp)
                                    }
                                } else {
                                    Spacer(Modifier.weight(0.4f))
                                }
                            }
                        }
                    }
                }

                // Header divider
                if (design.showHeaderDivider) {
                    HorizontalDivider(thickness = 1.5.dp, color = blueColor)
                    if (design.headerStyle == "double_line") {
                        HorizontalDivider(thickness = 0.8.dp, color = blueColor.copy(alpha = 0.65f))
                    }
                }

                // Title row + amount & number badges (matches reference screenshot!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Amount box
                    Surface(
                        shape = RoundedCornerShape(cellCorner),
                        color = Color.White,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.weight(0.95f)
                    ) {
                        Text(
                            text = "1,000,000 $currencySymbol",
                            color = redColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = baseFont.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                    // Title box
                    val titleShape = when (design.titleBoxStyle) {
                        "colored_rounded", "rounded_border" -> RoundedCornerShape(14.dp)
                        "bottom_line" -> RoundedCornerShape(0.dp)
                        else -> RoundedCornerShape(4.dp)
                    }
                    val titleBg = when (design.titleBoxStyle) {
                        "classic_box", "rounded_border", "bottom_line" -> Color.White
                        else -> blueColor.copy(alpha = 0.30f)
                    }
                    val titleBorder = when (design.titleBoxStyle) {
                        "bottom_line" -> null
                        else -> BorderStroke(1.dp, blueColor)
                    }
                    Surface(
                        shape = titleShape,
                        color = titleBg,
                        border = titleBorder,
                        modifier = Modifier.weight(1.45f)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = titleText,
                                color = if (design.titleBoxStyle == "colored") blueColor else generalColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = (baseFont + 1.0).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                            if (design.titleBoxStyle == "bottom_line") {
                                HorizontalDivider(thickness = 2.dp, color = blueColor)
                            }
                        }
                    }
                    // Doc number box
                    Surface(
                        shape = RoundedCornerShape(cellCorner),
                        color = Color.White,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.weight(0.65f)
                    ) {
                        Text(
                            text = "3749",
                            color = redColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = baseFont.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                }

                // Date line
                if (stampDate.isNotBlank()) {
                    Text(
                        text = "التاريخ: $stampDate",
                        color = generalColor.copy(alpha = 0.85f),
                        fontSize = (baseFont - 1.5).sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                // Body preview per docType
                when (docType) {
                    "voucher", "notice", "remit" -> {
                        val firstLine = if (subType == "payment" || subType == "debit_notice") {
                            design.paymentFirstLine.ifBlank { "عليكم مبلغ /" }
                        } else {
                            design.receiptFirstLine.ifBlank { "لكم مبلغ /" }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("الأخ / حساب تجريبي", fontSize = baseFont.sp, color = generalColor, fontWeight = FontWeight.SemiBold)
                                Text("المحترم", fontSize = baseFont.sp, color = generalColor)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(firstLine, fontSize = baseFont.sp, color = generalColor, fontWeight = FontWeight.Bold)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(cellCorner),
                                    border = BorderStroke(1.dp, borderColor),
                                    color = blueColor.copy(alpha = altShade.toFloat().coerceAtMost(0.12f))
                                ) {
                                    Text(
                                        text = "مليون $currencySymbol فقط لا غير",
                                        fontSize = (baseFont - 0.5).sp,
                                        color = generalColor,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text("وذلك مقابل / تحويل رصيد", fontSize = (baseFont - 0.5).sp, color = generalColor.copy(alpha = 0.85f))
                            if (design.showRemainingBalance) {
                                Text(
                                    text = "الرصيد المتبقي (${design.creditWord}): 250,000 $currencySymbol",
                                    fontSize = (baseFont - 0.5).sp,
                                    color = blueColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    else -> {
                        // Tabular preview (invoice, quote, warehouse, ledger)
                        val hdrBg = when (hfStyle) {
                            "light" -> blueColor.copy(alpha = 0.14f)
                            "colored_line" -> Color.White
                            else -> blueColor
                        }
                        val cols = when (docType) {
                            "warehouse" -> listOf("الصنف", "الوحدة", "الكمية")
                            "ledger" -> listOf("البيان", design.creditWord, design.debitWord, "الرصيد")
                            else -> listOf("الصنف", "الكمية", "السعر", "الإجمالي")
                        }
                        val sampleRows = when (docType) {
                            "warehouse" -> listOf(
                                listOf("صنف تجريبي 1", "كرتون", "5"),
                                listOf("صنف تجريبي 2", "حبة", "12")
                            )
                            "ledger" -> listOf(
                                listOf("مبيعات نقدية", "15,000", "—", "15,000"),
                                listOf("دفعة سند قبض", "—", "5,000", "10,000")
                            )
                            else -> listOf(
                                listOf("صنف تجريبي 1", "5", "4,500", "22,500"),
                                listOf("صنف تجريبي 2", "12", "1,250", "15,000")
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (tableBorders == "light") 0.5.dp else 1.dp,
                                    color = borderColor.copy(alpha = if (tableBorders == "light") 0.5f else 1f),
                                    shape = RoundedCornerShape(cellCorner)
                                )
                                .clip(RoundedCornerShape(cellCorner))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(hdrBg)
                                    .padding(vertical = rowPadV, horizontal = 4.dp)
                            ) {
                                cols.forEachIndexed { idx, c ->
                                    Text(
                                        text = c,
                                        color = if (hfStyle == "colored_line") blueColor else tableHeaderTextColor,
                                        fontSize = (baseFont - 1.0).sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(if (idx == 0) 1.5f else 1f),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (hfStyle == "colored_line") {
                                HorizontalDivider(thickness = 1.5.dp, color = blueColor)
                            }
                            sampleRows.forEachIndexed { rIdx, rVals ->
                                val rBg = if (rIdx % 2 == 1) blueColor.copy(alpha = altShade.toFloat()) else Color.White
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rBg)
                                        .padding(vertical = rowPadV, horizontal = 4.dp)
                                ) {
                                    rVals.forEachIndexed { cIdx, v ->
                                        Text(
                                            text = v,
                                            color = if (cIdx == 3) redColor else generalColor,
                                            fontSize = (baseFont - 1.2).sp,
                                            fontWeight = if (cIdx == 3) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(if (cIdx == 0) 1.5f else 1f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (tableBorders != "vertical" && rIdx < sampleRows.lastIndex) {
                                    HorizontalDivider(thickness = 0.6.dp, color = borderColor.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }

                // Custom note preview
                val note = design.docNotes[docType].orEmpty()
                if (note.isNotBlank()) {
                    Text(
                        text = note,
                        fontSize = (baseFont - 1.5).sp,
                        color = generalColor.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Compact signatures/stamp strip
                val isInvLike = docType == "invoice" || docType == "quote"
                val showSign = when {
                    docType == "invoice" -> design.showSignStampOnInvoices
                    docType == "quote" -> design.showSignStampOnQuotes != "none"
                    else -> true
                }
                if (showSign && (signBmp != null || stampBmp != null)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = when (design.signStampPosition) {
                            "right" -> Arrangement.Start
                            "left" -> Arrangement.End
                            "center" -> Arrangement.Center
                            else -> Arrangement.SpaceBetween
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (signBmp != null && (docType != "quote" || design.showSignStampOnQuotes == "sign" || design.showSignStampOnQuotes == "both")) {
                            Image(
                                bitmap = signBmp,
                                contentDescription = "التوقيع",
                                modifier = Modifier.height((22 + design.signaturePrintSize * 0.4).coerceIn(16.0, 42.0).dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        if (stampBmp != null && (docType != "quote" || design.showSignStampOnQuotes == "stamp" || design.showSignStampOnQuotes == "both")) {
                            Image(
                                bitmap = stampBmp,
                                contentDescription = "الختم",
                                modifier = Modifier.size((24 + design.stampPrintSize * 0.4).coerceIn(18.0, 44.0).dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                } else if (isInvLike && design.showSignStampOnInvoices) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf(design.invSignLabel1, design.invSignLabel2, design.invSignLabel3, design.invSignLabel4).forEach { lbl ->
                            Text(lbl, fontSize = 7.5.sp, color = generalColor.copy(alpha = 0.7f), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Footer preview
                if (design.showFooter) {
                    HorizontalDivider(thickness = 0.6.dp, color = Color(0xFFB0BEC5))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = design.footerText.ifBlank { "الإداري الشامل برو" },
                            fontSize = 7.5.sp,
                            color = Color(0xFF607D8B),
                            maxLines = 1
                        )
                        if (design.showPageNumbers) {
                            Text("1 / 1", fontSize = 7.5.sp, color = Color(0xFF607D8B))
                        }
                    }
                }
            }
        }
    }
}
