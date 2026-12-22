package com.example.ui.screens.docdesigner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocTypeDesignOverride
import com.example.data.DocumentDesignSettings
import com.example.data.toEnglishDigits
import com.example.ui.YafaceDropdown

private data class TemplatePreset(val key: String, val label: String)

private val TEMPLATE_PRESETS = listOf(
    TemplatePreset("classic", "كلاسيكي"),
    TemplatePreset("grid", "مخطط"),
    TemplatePreset("modern", "حديث"),
    TemplatePreset("soft", "ناعم"),
    TemplatePreset("simple", "بسيط"),
    TemplatePreset("colored_borders", "حدود ملونة")
)

private val TABLE_TEXT_SWATCHES = listOf("#FFFFFF", "#000000", "#1E3A8A", "#7F1D1D", "#14532D", "#9A3412")
private val HEADER_TEXT_SWATCHES = listOf("#374151", "#000000", "#0D47A1", "#1B5E20", "#7B1FA2", "#BF360C")
private val GENERAL_COLOR_SWATCHES = listOf("#000000", "#1F2937", "#374151", "#0F172A", "#3E2723")
private val BLUE_COLOR_SWATCHES = listOf("#1E40AF", "#0D47A1", "#1D4ED8", "#0369A1", "#312E81")
private val RED_COLOR_SWATCHES = listOf("#DC2628", "#991B1B", "#7F1D1D", "#C2410C", "#B91C1C")
private val FONT_OPTIONS = listOf("Tajawal", "Cairo", "Tahoma", "Arial", "Amiri")

@Composable
fun SectionTemplates(
    design: DocumentDesignSettings,
    docType: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    val override = design.customByDoc[docType]
    val useCustom = override?.enabled == true
    val activeTemplate = if (useCustom) override!!.template else design.template
    val activeLayout = if (useCustom) override!!.layout else design.layout
    val activeBorders = if (useCustom) override!!.tableBorders else design.tableBorders
    val activeBorderColor = if (useCustom) override!!.borderColorMode else design.borderColorMode
    val activeCellShape = if (useCustom) override!!.cellShape else design.cellShape
    val activeCellGap = if (useCustom) override!!.cellGap else design.cellGap
    val activeHfStyle = if (useCustom) override!!.headerFooterStyle else design.headerFooterStyle
    val activeHdrTxtColor = if (useCustom) override!!.headerTextColor else design.headerTextColor
    val activeFtrTxtColor = if (useCustom) override!!.footerTextColor else design.footerTextColor
    val activeAltShade = if (useCustom) override!!.altRowShade else design.altRowShade
    val activeDensity = if (useCustom) override!!.cellDensity else design.cellDensity

    fun applyField(transform: (DocTypeDesignOverride) -> DocTypeDesignOverride, globalTransform: (DocumentDesignSettings) -> DocumentDesignSettings) {
        if (useCustom) {
            val map = design.customByDoc.toMutableMap()
            val cur = (map[docType] ?: DocTypeDesignOverride(enabled = true)).copy(enabled = true)
            map[docType] = transform(cur)
            onUpdate(design.copy(customByDoc = map))
        } else {
            onUpdate(globalTransform(design))
        }
    }

    DesignerAccordion(
        number = 1,
        title = "القوالب",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_1"
    ) {
        DesignerSectionLabel("قالب الطباعة")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TEMPLATE_PRESETS.forEach { preset ->
                val selected = activeTemplate == preset.key
                TemplateThumbnailCard(
                    preset = preset,
                    selected = selected,
                    onClick = {
                        applyField(
                            { it.copy(template = preset.key) },
                            { applyPresetDefaults(it.copy(template = preset.key), preset.key) }
                        )
                    }
                )
            }
        }
        Text(
            text = "القالب الحالي: ${TEMPLATE_PRESETS.firstOrNull { it.key == activeTemplate }?.label ?: activeTemplate}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DesignerSwitchRow(
            label = "تصميم خاص بهذا المستند",
            checked = useCustom,
            helper = "عند التفعيل تُحفظ قوالب الجداول وتخطيط المستند لهذا النوع وحده. أما الرأس والذيل والألوان والإطار والعلامة المائية فموحدة لكل المستندات."
        ) { enabled ->
            val map = design.customByDoc.toMutableMap()
            val cur = map[docType] ?: DocTypeDesignOverride(
                template = design.template,
                layout = design.layout,
                tableBorders = design.tableBorders,
                borderColorMode = design.borderColorMode,
                cellShape = design.cellShape,
                cellGap = design.cellGap,
                headerFooterStyle = design.headerFooterStyle,
                headerTextColor = design.headerTextColor,
                footerTextColor = design.footerTextColor,
                altRowShade = design.altRowShade,
                cellDensity = design.cellDensity
            )
            map[docType] = cur.copy(enabled = enabled)
            onUpdate(design.copy(customByDoc = map))
        }

        DesignerSectionLabel("تخطيط المستند")
        DesignerOptionGrid(
            options = listOf(
                "classic" to "كلاسيكي",
                "cards" to "بطاقات",
                "receipt" to "إيصال",
                "official" to "رسمي",
                "simple" to "بسيط",
                "stripe" to "شريط",
                "two_col" to "عمودان",
                "framed" to "مؤطر"
            ),
            selected = activeLayout,
            columns = 3
        ) { v -> applyField({ it.copy(layout = v) }, { it.copy(layout = v) }) }

        DesignerSectionLabel("حدود الجداول")
        DesignerOptionGrid(
            options = listOf(
                "full" to "كاملة",
                "horizontal" to "أفقية فقط",
                "vertical" to "عمودية فقط",
                "light" to "خفيفة"
            ),
            selected = activeBorders,
            columns = 3
        ) { v -> applyField({ it.copy(tableBorders = v) }, { it.copy(tableBorders = v) }) }

        DesignerSectionLabel("لون الحدود")
        DesignerOptionGrid(
            options = listOf(
                "current" to "الحالي",
                "gray" to "رمادي",
                "brand" to "بلون الهوية"
            ),
            selected = activeBorderColor,
            columns = 3
        ) { v -> applyField({ it.copy(borderColorMode = v) }, { it.copy(borderColorMode = v) }) }

        DesignerSectionLabel("شكل الخلايا")
        DesignerOptionGrid(
            options = listOf(
                "sharp" to "حادة",
                "soft" to "حواف ناعمة",
                "separated" to "منفصلة",
                "separated_rounded" to "منفصلة بحواف ناعمة"
            ),
            selected = activeCellShape,
            columns = 3
        ) { v -> applyField({ it.copy(cellShape = v) }, { it.copy(cellShape = v) }) }

        DesignerStepperRow(
            label = "الهامش بين الخلايا",
            value = activeCellGap,
            step = 1.0,
            min = 0.0,
            max = 14.0
        ) { v -> applyField({ it.copy(cellGap = v) }, { it.copy(cellGap = v) }) }

        DesignerSectionLabel("رأس الجدول وذيله")
        DesignerOptionGrid(
            options = listOf(
                "filled" to "معبأ باللون",
                "light" to "فاتح",
                "colored_line" to "خط ملون"
            ),
            selected = activeHfStyle,
            columns = 3
        ) { v -> applyField({ it.copy(headerFooterStyle = v) }, { it.copy(headerFooterStyle = v) }) }

        DesignerColorRow("لون كتابة رأس الجدول", activeHdrTxtColor, TABLE_TEXT_SWATCHES) { v ->
            applyField({ it.copy(headerTextColor = v) }, { it.copy(headerTextColor = v) })
        }
        DesignerColorRow("لون كتابة ذيل الجدول", activeFtrTxtColor, TABLE_TEXT_SWATCHES) { v ->
            applyField({ it.copy(footerTextColor = v) }, { it.copy(footerTextColor = v) })
        }

        DesignerStepperRow(
            label = "درجة تظليل الأسطر المتناوبة (%)",
            value = activeAltShade,
            step = 2.0,
            min = 0.0,
            max = 40.0
        ) { v -> applyField({ it.copy(altRowShade = v) }, { it.copy(altRowShade = v) }) }

        DesignerSectionLabel("كثافة الخلايا")
        DesignerOptionGrid(
            options = listOf(
                "compact" to "متقاربة",
                "normal" to "عادية",
                "spacious" to "واسعة"
            ),
            selected = activeDensity,
            columns = 3
        ) { v -> applyField({ it.copy(cellDensity = v) }, { it.copy(cellDensity = v) }) }
    }
}

private fun applyPresetDefaults(d: DocumentDesignSettings, preset: String): DocumentDesignSettings = when (preset) {
    "classic" -> d.copy(tableBorders = "full", borderColorMode = "current", cellShape = "sharp", headerFooterStyle = "filled", altRowShade = 0.0)
    "grid" -> d.copy(tableBorders = "full", borderColorMode = "current", cellShape = "sharp", headerFooterStyle = "light", altRowShade = 8.0)
    "modern" -> d.copy(tableBorders = "horizontal", borderColorMode = "gray", cellShape = "sharp", headerFooterStyle = "filled", altRowShade = 10.0)
    "soft" -> d.copy(tableBorders = "light", borderColorMode = "brand", cellShape = "separated_rounded", headerFooterStyle = "light", altRowShade = 14.0)
    "simple" -> d.copy(tableBorders = "horizontal", borderColorMode = "gray", cellShape = "sharp", headerFooterStyle = "colored_line", altRowShade = 0.0)
    else -> d.copy(tableBorders = "horizontal", borderColorMode = "brand", cellShape = "separated_rounded", headerFooterStyle = "filled", altRowShade = 12.0)
}

@Composable
private fun TemplateThumbnailCard(
    preset: TemplatePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("template_card_${preset.key}"),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) DesignerLightBlueBg else Color.White,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) DesignerNavy else DesignerBorderGray)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE0E6EE), RoundedCornerShape(6.dp))
                    .padding(5.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    // Mini header bar
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Box(Modifier.width(22.dp).height(4.dp).background(Color(0xFFB0BEC5)))
                        Box(Modifier.width(18.dp).height(4.dp).background(Color(0xFFB0BEC5)))
                    }
                    Spacer(Modifier.height(1.dp))
                    val barColor = when (preset.key) {
                        "simple" -> Color(0xFF90A4AE)
                        "grid" -> Color(0xFF374151)
                        else -> DesignerBlueAccent
                    }
                    repeat(5) { idx ->
                        val rowBg = when {
                            preset.key == "soft" -> Color(0xFFE8EEF7)
                            idx == 0 && preset.key != "simple" -> barColor.copy(alpha = 0.5f)
                            idx % 2 == 1 && (preset.key == "modern" || preset.key == "colored_borders") -> barColor.copy(alpha = 0.18f)
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (idx == 0) 9.dp else 7.dp)
                                .background(rowBg, RoundedCornerShape(if (preset.key == "soft") 3.dp else 0.dp))
                                .border(
                                    width = if (preset.key == "grid" || preset.key == "classic") 0.6.dp else if (preset.key == "colored_borders") 0.5.dp else 0.dp,
                                    color = if (preset.key == "grid") Color(0xFF374151) else barColor.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(if (preset.key == "soft") 3.dp else 0.dp)
                                )
                        )
                    }
                }
            }
            Text(
                text = preset.label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (selected) DesignerNavy else Color(0xFF374151),
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SectionPaperOutput(
    design: DocumentDesignSettings,
    printPaper: String,
    printOrientation: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPaperChange: (String) -> Unit,
    onOrientationChange: (String) -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    DesignerAccordion(
        number = 2,
        title = "الورق والإخراج",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_2"
    ) {
        DesignerSectionLabel("حجم الورق")
        DesignerOptionGrid(
            options = listOf("A4" to "A4", "A5" to "A5", "80mm" to "رول 80mm", "58mm" to "رول 58mm"),
            selected = printPaper,
            columns = 4,
            onSelect = onPaperChange
        )
        DesignerSectionLabel("اتجاه الطباعة")
        DesignerOptionGrid(
            options = listOf("portrait" to "عمودي", "landscape" to "أفقي"),
            selected = printOrientation,
            columns = 2,
            onSelect = onOrientationChange
        )
        DesignerSectionLabel("صيغة الإخراج الافتراضية")
        DesignerOptionGrid(
            options = listOf("pdf" to "PDF", "image" to "صورة"),
            selected = design.outputFormat,
            columns = 2
        ) { onUpdate(design.copy(outputFormat = it)) }
        DesignerStepperRow(
            label = "هامش الصفحة (مم)",
            value = design.pageMarginMm,
            step = 1.0,
            min = 2.0,
            max = 24.0
        ) { onUpdate(design.copy(pageMarginMm = it)) }
    }
}

@Composable
fun SectionHeaderLogo(
    design: DocumentDesignSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPickLogo: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    val logoBmp = remember(design.logoBase64) { decodeBase64Image(design.logoBase64) }

    DesignerAccordion(
        number = 3,
        title = "الرأس والشعار",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_3"
    ) {
        DesignerColorRow("لون نصوص بيانات الرأس", design.headerTextColorMode, HEADER_TEXT_SWATCHES) {
            onUpdate(design.copy(headerTextColorMode = it))
        }
        DesignerSwitchRow(
            label = "استخدام ترويسة جاهزة (صورة كاملة)",
            checked = design.useFullHeaderImage,
            helper = "عند التفعيل يتم عرض صورة الشعار كترويسة كاملة بعرض الورقة وإخفاء البيانات النصية."
        ) { onUpdate(design.copy(useFullHeaderImage = it)) }

        DesignerSectionLabel("صورة الشعار")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPickLogo,
                colors = ButtonDefaults.buttonColors(containerColor = DesignerNavy),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("من المعرض", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { onUpdate(design.copy(logoBase64 = "")) },
                enabled = design.logoBase64.isNotBlank(),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("حذف", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            if (logoBmp != null) {
                Image(
                    bitmap = logoBmp,
                    contentDescription = "معاينة الشعار",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, DesignerBorderGray, RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text("لا توجد صورة", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        DesignerStepperRow(
            label = "حجم الشعار عند الطباعة",
            value = design.logoPrintSize,
            step = 2.0,
            min = -10.0,
            max = 40.0,
            helper = "الترويسة الكاملة: الارتفاع 60 + 3×الحجم (حتى 200). الشعار فقط: 60 + 2×الحجم."
        ) { onUpdate(design.copy(logoPrintSize = it)) }

        DesignerSwitchRow("عرض بيانات رأس الصفحة", design.showHeaderInfo) {
            onUpdate(design.copy(showHeaderInfo = it))
        }

        DesignerSectionLabel("نموذج الرأس")
        DesignerOptionGrid(
            options = listOf(
                "classic" to "كلاسيكي (الحالي)",
                "prominent" to "الاسم البارز",
                "centered" to "وسطي",
                "colored_bar" to "شريط ملون",
                "side_card" to "بطاقة جانبية",
                "framed" to "مؤطر",
                "double_line" to "خط مزدوج",
                "simple" to "بسيط"
            ),
            selected = design.headerStyle,
            columns = 3
        ) { onUpdate(design.copy(headerStyle = it)) }

        DesignerStepperRow("حجم اسم المنشأة", design.companyNameSizeDelta, 1.0, -6.0, 16.0) {
            onUpdate(design.copy(companyNameSizeDelta = it))
        }
        DesignerStepperRow("حجم سطر البيانات", design.infoLineSizeDelta, 1.0, -6.0, 10.0) {
            onUpdate(design.copy(infoLineSizeDelta = it))
        }

        DesignerSwitchRow("إظهار البيانات الإنجليزية", design.showEnglishInfo) {
            onUpdate(design.copy(showEnglishInfo = it))
        }
        DesignerSwitchRow("إظهار الرقم الضريبي في الرأس", design.showTaxNumber) {
            onUpdate(design.copy(showTaxNumber = it))
        }
        if (design.showTaxNumber) {
            OutlinedTextField(
                value = design.taxNumber,
                onValueChange = { onUpdate(design.copy(taxNumber = it.toEnglishDigits())) },
                label = { Text("الرقم الضريبي") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        DesignerSwitchRow("خط فاصل تحت الرأس", design.showHeaderDivider) {
            onUpdate(design.copy(showHeaderDivider = it))
        }

        DesignerStepperRow("عرض مربع العنوان", design.titleBoxWidth, 10.0, 120.0, 360.0) {
            onUpdate(design.copy(titleBoxWidth = it))
        }

        DesignerSectionLabel("نموذج مربع العنوان")
        DesignerOptionGrid(
            options = listOf(
                "auto" to "حسب نموذج الرأس",
                "classic_box" to "مربع كلاسيكي",
                "colored" to "ملون",
                "colored_rounded" to "ملون بحواف دائرية",
                "rounded_border" to "إطار دائري",
                "bottom_line" to "خط سفلي"
            ),
            selected = design.titleBoxStyle,
            columns = 3
        ) { onUpdate(design.copy(titleBoxStyle = it)) }

        DesignerStepperRow("مسافة صفوف الرأس", design.headerRowGap, 1.0, 0.0, 20.0) {
            onUpdate(design.copy(headerRowGap = it))
        }
        DesignerStepperRow("المسافة بعد الرأس", design.headerSpaceAfter, 1.0, 0.0, 30.0) {
            onUpdate(design.copy(headerSpaceAfter = it))
        }
        DesignerStepperRow("المسافة فوق الرأس", design.headerSpaceBefore, 1.0, 0.0, 30.0) {
            onUpdate(design.copy(headerSpaceBefore = it))
        }

        OutlinedTextField(
            value = design.nameAr,
            onValueChange = { onUpdate(design.copy(nameAr = it.toEnglishDigits())) },
            label = { Text("الاسم باللغة العربية") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.addressAr,
            onValueChange = { onUpdate(design.copy(addressAr = it.toEnglishDigits())) },
            label = { Text("العنوان باللغة العربية") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.contactsText,
            onValueChange = { onUpdate(design.copy(contactsText = it.toEnglishDigits())) },
            label = { Text("أرقام التواصل") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.nameEn,
            onValueChange = { onUpdate(design.copy(nameEn = it.toEnglishDigits())) },
            label = { Text("الاسم باللغة الإنجليزية") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.addressEn,
            onValueChange = { onUpdate(design.copy(addressEn = it.toEnglishDigits())) },
            label = { Text("العنوان باللغة الإنجليزية") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SectionFonts(
    design: DocumentDesignSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    DesignerAccordion(
        number = 4,
        title = "الخطوط",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_4"
    ) {
        YafaceDropdown(
            label = "خط المتن",
            items = FONT_OPTIONS,
            selected = design.bodyFont,
            itemLabel = { if (it == "Tajawal") "خط تجول (Tajawal)" else it },
            onSelect = { onUpdate(design.copy(bodyFont = it)) }
        )
        DesignerStepperRow("حجم الخط", design.bodyFontSizeDelta, 1.0, -4.0, 10.0) {
            onUpdate(design.copy(bodyFontSizeDelta = it))
        }
        DesignerStepperRow("المسافة بين السطور في نصوص وجداول المستند", design.bodyLineHeight, 0.1, 0.9, 2.2) {
            onUpdate(design.copy(bodyLineHeight = it))
        }
        YafaceDropdown(
            label = "خط الترويسة",
            items = FONT_OPTIONS,
            selected = design.headerFont,
            itemLabel = { if (it == "Cairo") "خط القاهرة (Cairo)" else it },
            onSelect = { onUpdate(design.copy(headerFont = it)) }
        )
        DesignerStepperRow("حجم خط رأس الصفحة (الترويسة)", design.headerFontSizeDelta, 1.0, -4.0, 10.0) {
            onUpdate(design.copy(headerFontSizeDelta = it))
        }
        DesignerStepperRow("المسافة بين السطور في الترويسة", design.headerLineHeight, 0.1, 0.9, 2.2) {
            onUpdate(design.copy(headerLineHeight = it))
        }
        DesignerColorRow("لون الطباعة العام (الأسود)", design.generalTextColor, GENERAL_COLOR_SWATCHES) {
            onUpdate(design.copy(generalTextColor = it))
        }
        DesignerColorRow("لون الخط الأزرق (الأرصدة والعناوين)", design.blueTextColor, BLUE_COLOR_SWATCHES) {
            onUpdate(design.copy(blueTextColor = it))
        }
        DesignerColorRow("لون الخط الأحمر (المدين والمبالغ والأرقام)", design.redTextColor, RED_COLOR_SWATCHES) {
            onUpdate(design.copy(redTextColor = it))
        }
    }
}
