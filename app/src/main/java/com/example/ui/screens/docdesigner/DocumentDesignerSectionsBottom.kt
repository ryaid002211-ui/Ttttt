package com.example.ui.screens.docdesigner

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentDesignSettings
import com.example.data.toEnglishDigits

private val FRAME_COLOR_SWATCHES = listOf("#0D47A1", "#000000", "#374151", "#1B5E20", "#8B0000")

@Composable
fun SectionDataDisplay(
    design: DocumentDesignSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    DesignerAccordion(
        number = 5,
        title = "عرض البيانات",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_5"
    ) {
        DesignerSwitchRow("عرض الوقت في الطباعة", design.showPrintTime) {
            onUpdate(design.copy(showPrintTime = it))
        }
        DesignerSwitchRow("عرض تاريخ الطباعة", design.showPrintDate) {
            onUpdate(design.copy(showPrintDate = it))
        }
        DesignerSwitchRow(
            label = "إضافة الرصيد المتبقي في السند",
            checked = design.showRemainingBalance,
            helper = "إعداد واحد مشترك بين السند والفاتورة والعرض والمخزني."
        ) { onUpdate(design.copy(showRemainingBalance = it)) }
    }
}

@Composable
fun SectionLabels(
    design: DocumentDesignSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    DesignerAccordion(
        number = 6,
        title = "الكلمات الدلالية والنصوص",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_6"
    ) {
        OutlinedTextField(
            value = design.debitWord,
            onValueChange = { onUpdate(design.copy(debitWord = it.toEnglishDigits())) },
            label = { Text("كلمة «عليه» (عمود المدين ونص الرصيد)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.creditWord,
            onValueChange = { onUpdate(design.copy(creditWord = it.toEnglishDigits())) },
            label = { Text("كلمة «له» (عمود الدائن ونص الرصيد)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.receiptFirstLine,
            onValueChange = { onUpdate(design.copy(receiptFirstLine = it.toEnglishDigits())) },
            label = { Text("سند قبض السطر الأول") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = design.paymentFirstLine,
            onValueChange = { onUpdate(design.copy(paymentFirstLine = it.toEnglishDigits())) },
            label = { Text("سند صرف السطر الأول") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SectionSignatures(
    design: DocumentDesignSettings,
    docType: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPickSignature: () -> Unit,
    onPickStamp: () -> Unit,
    onOpenDrawPad: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    val signBmp = remember(design.signatureBase64) { decodeBase64Image(design.signatureBase64) }
    val stampBmp = remember(design.stampBase64) { decodeBase64Image(design.stampBase64) }
    val noteLabel = when (docType) {
        "remit" -> "ملاحظة أسفل سندات الحوالات"
        "invoice" -> "ملاحظة أسفل الفواتير"
        "quote" -> "ملاحظة أسفل عروض الأسعار والطلبيات"
        "warehouse" -> "ملاحظة أسفل المستندات المخزنية"
        "ledger" -> "ملاحظة أسفل كشف الحساب"
        "notice" -> "ملاحظة أسفل الإشعارات"
        else -> "ملاحظة أسفل السندات"
    }

    DesignerAccordion(
        number = 7,
        title = "التواقيع والختم والملاحظات",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_7"
    ) {
        DesignerSwitchRow(
            label = "الكلمة فوق الختم والتوقيع",
            checked = design.labelOverSignStamp,
            helper = "الكلمة في وسط الصورة أفقياً وعمودياً، والصورة تحتها فلا تغطيها خلفية الختم أو التوقيع."
        ) { onUpdate(design.copy(labelOverSignStamp = it)) }

        DesignerSectionLabel("موضع الختم والتوقيع")
        DesignerOptionGrid(
            options = listOf(
                "split" to "كل واحد في جهة",
                "right" to "يمين الصفحة",
                "left" to "يسار الصفحة",
                "center" to "وسط الصفحة"
            ),
            selected = design.signStampPosition,
            columns = 3
        ) { onUpdate(design.copy(signStampPosition = it)) }

        DesignerStepperRow("هامش الختم والتوقيع من الجانبين", design.signStampSideMargin, 2.0, 0.0, 60.0) {
            onUpdate(design.copy(signStampSideMargin = it))
        }
        DesignerStepperRow("المسافة فوق الختم والتوقيع", design.signStampSpaceTop, 2.0, 0.0, 60.0) {
            onUpdate(design.copy(signStampSpaceTop = it))
        }
        DesignerStepperRow("المسافة تحت الختم والتوقيع", design.signStampSpaceBottom, 2.0, 0.0, 60.0) {
            onUpdate(design.copy(signStampSpaceBottom = it))
        }

        DesignerSwitchRow("إظهار نص تحت التوقيع", design.showTextUnderSign) {
            onUpdate(design.copy(showTextUnderSign = it))
        }
        DesignerSwitchRow("إظهار نص تحت الختم", design.showTextUnderStamp) {
            onUpdate(design.copy(showTextUnderStamp = it))
        }
        DesignerStepperRow("مسافة التوقيع من الأسماء", design.signNamesGap, 2.0, 0.0, 80.0) {
            onUpdate(design.copy(signNamesGap = it))
        }

        if (docType == "invoice" || docType == "quote" || docType == "warehouse") {
            DesignerSectionLabel("توقيع الفاتورة والمخزني")
            OutlinedTextField(design.invSignLabel1, { onUpdate(design.copy(invSignLabel1 = it.toEnglishDigits())) }, label = { Text("توقيع الفاتورة الأول") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(design.invSignLabel2, { onUpdate(design.copy(invSignLabel2 = it.toEnglishDigits())) }, label = { Text("توقيع الفاتورة الثاني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(design.invSignLabel3, { onUpdate(design.copy(invSignLabel3 = it.toEnglishDigits())) }, label = { Text("توقيع الفاتورة الثالث") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(design.invSignLabel4, { onUpdate(design.copy(invSignLabel4 = it.toEnglishDigits())) }, label = { Text("توقيع الفاتورة الرابع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            DesignerSwitchRow("عرض الختم والتوقيع على الفواتير", design.showSignStampOnInvoices) {
                onUpdate(design.copy(showSignStampOnInvoices = it))
            }
            DesignerSectionLabel("عرض الختم والتوقيع على عروض الأسعار والطلبيات")
            DesignerOptionGrid(
                options = listOf("sign" to "التوقيع", "stamp" to "الختم", "both" to "الكل", "none" to "إخفاء"),
                selected = design.showSignStampOnQuotes,
                columns = 4
            ) { onUpdate(design.copy(showSignStampOnQuotes = it)) }
        } else {
            DesignerSectionLabel("توقيع السندات", "توقيع السند يظهر في الإشعار أيضاً.")
            OutlinedTextField(design.signLabel1, { onUpdate(design.copy(signLabel1 = it.toEnglishDigits())) }, label = { Text("توقيع السند الأول") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(design.signLabel2, { onUpdate(design.copy(signLabel2 = it.toEnglishDigits())) }, label = { Text("توقيع السند الثاني") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(design.signLabel3, { onUpdate(design.copy(signLabel3 = it.toEnglishDigits())) }, label = { Text("توقيع السند الثالث") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(design.signLabel4, { onUpdate(design.copy(signLabel4 = it.toEnglishDigits())) }, label = { Text("توقيع السند الرابع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }

        OutlinedTextField(
            value = design.docNotes[docType].orEmpty(),
            onValueChange = { txt ->
                val map = design.docNotes.toMutableMap()
                map[docType] = txt.toEnglishDigits()
                onUpdate(design.copy(docNotes = map))
            },
            label = { Text(noteLabel) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        DesignerSectionLabel("صورة التوقيع")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickSignature,
                colors = ButtonDefaults.buttonColors(containerColor = DesignerNavy),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("من المعرض", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = onOpenDrawPad,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("رسم التوقيع", fontWeight = FontWeight.Bold, color = DesignerNavy) }
            if (signBmp != null) {
                Image(
                    bitmap = signBmp,
                    contentDescription = "معاينة التوقيع",
                    modifier = Modifier
                        .size(56.dp, 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, DesignerBorderGray, RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Fit
                )
                TextButton(onClick = { onUpdate(design.copy(signatureBase64 = "")) }) {
                    Text("حذف", fontSize = 12.sp)
                }
            } else {
                Text("لا توجد صورة", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        DesignerSectionLabel("صورة الختم")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onPickStamp,
                colors = ButtonDefaults.buttonColors(containerColor = DesignerNavy),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("من المعرض", fontWeight = FontWeight.Bold) }
            if (stampBmp != null) {
                Image(
                    bitmap = stampBmp,
                    contentDescription = "معاينة الختم",
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, DesignerBorderGray, RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Fit
                )
                TextButton(onClick = { onUpdate(design.copy(stampBase64 = "")) }) {
                    Text("حذف", fontSize = 12.sp)
                }
            } else {
                Text("لا توجد صورة", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        DesignerStepperRow("حجم التوقيع عند الطباعة", design.signaturePrintSize, 2.0, -10.0, 50.0) {
            onUpdate(design.copy(signaturePrintSize = it))
        }
        DesignerStepperRow("حجم الختم عند الطباعة", design.stampPrintSize, 2.0, -10.0, 50.0) {
            onUpdate(design.copy(stampPrintSize = it))
        }
    }
}

@Composable
fun SectionFooter(
    design: DocumentDesignSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    DesignerAccordion(
        number = 8,
        title = "التذييل",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_8"
    ) {
        DesignerSwitchRow("إظهار تذييل الصفحة", design.showFooter) {
            onUpdate(design.copy(showFooter = it))
        }
        OutlinedTextField(
            value = design.footerText,
            onValueChange = { onUpdate(design.copy(footerText = it.toEnglishDigits())) },
            label = { Text("نص التذييل المخصص") },
            placeholder = { Text("الإداري الشامل برو") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        DesignerSwitchRow("إظهار أرقام الصفحات", design.showPageNumbers) {
            onUpdate(design.copy(showPageNumbers = it))
        }
        DesignerStepperRow("حجم خط التذييل", design.footerFontSize, 0.5, 8.0, 14.0) {
            onUpdate(design.copy(footerFontSize = it))
        }
    }
}

@Composable
fun SectionFrameWatermark(
    design: DocumentDesignSettings,
    expanded: Boolean,
    onToggle: () -> Unit,
    onUpdate: (DocumentDesignSettings) -> Unit
) {
    DesignerAccordion(
        number = 9,
        title = "الإطار والعلامة المائية",
        expanded = expanded,
        onToggle = onToggle,
        testTag = "designer_section_9"
    ) {
        DesignerSwitchRow("تفعيل إطار حول الصفحة", design.frameEnabled) {
            onUpdate(design.copy(frameEnabled = it))
        }
        if (design.frameEnabled) {
            DesignerSectionLabel("شكل الإطار")
            DesignerOptionGrid(
                options = listOf(
                    "single" to "مفرد",
                    "double" to "مزدوج",
                    "rounded" to "حواف دائرية",
                    "dashed" to "متقطع"
                ),
                selected = design.frameStyle,
                columns = 4
            ) { onUpdate(design.copy(frameStyle = it)) }
            DesignerStepperRow("سماكة الإطار", design.frameThickness, 0.5, 0.5, 5.0) {
                onUpdate(design.copy(frameThickness = it))
            }
            DesignerColorRow("لون الإطار", design.frameColorHex, FRAME_COLOR_SWATCHES) {
                onUpdate(design.copy(frameColorHex = it))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DesignerSwitchRow("تفعيل العلامة المائية", design.watermarkEnabled) {
            onUpdate(design.copy(watermarkEnabled = it))
        }
        if (design.watermarkEnabled) {
            DesignerSwitchRow("استخدام صورة الشعار كعلامة مائية", design.watermarkUseLogo) {
                onUpdate(design.copy(watermarkUseLogo = it))
            }
            if (!design.watermarkUseLogo) {
                OutlinedTextField(
                    value = design.watermarkText,
                    onValueChange = { onUpdate(design.copy(watermarkText = it.toEnglishDigits())) },
                    label = { Text("نص العلامة المائية") },
                    placeholder = { Text("اسم المنشأة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            DesignerStepperRow("شفافية العلامة المائية (%)", design.watermarkOpacity, 2.0, 2.0, 35.0) {
                onUpdate(design.copy(watermarkOpacity = it))
            }
        }
    }
}
