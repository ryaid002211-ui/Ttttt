package com.example.ui.screens.docdesigner

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StoreRepository
import com.example.ui.AndroidActions
import com.example.ui.PrintHtmlTemplates

@Composable
fun DocumentDesignerScreen(
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val store by StoreRepository.store.collectAsState()
    val savedSettings = store.settings

    // Work on a local draft so Cancel truly discards edits and Preview never mutates live printing before Save.
    var draft by remember {
        mutableStateOf(
            savedSettings.docDesign.copy(
                customByDoc = savedSettings.docDesign.customByDoc.mapValues { it.value.copy() }.toMutableMap(),
                docNotes = savedSettings.docDesign.docNotes.toMutableMap(),
                nameAr = savedSettings.docDesign.nameAr.ifBlank { savedSettings.store },
                addressAr = savedSettings.docDesign.addressAr.ifBlank { savedSettings.address },
                contactsText = savedSettings.docDesign.contactsText.ifBlank { savedSettings.phone },
                showPrintDate = savedSettings.docDesign.showPrintDate,
                showPrintTime = savedSettings.docDesign.showPrintTime
            )
        )
    }
    var paper by remember { mutableStateOf(savedSettings.printPaper.ifBlank { "A4" }) }
    var orientation by remember { mutableStateOf(savedSettings.printOrientation.ifBlank { "portrait" }) }
    var docType by remember { mutableStateOf("voucher") }
    var subType by remember { mutableStateOf("receipt") }
    var expandedSection by remember { mutableIntStateOf(1) }
    var showDrawPad by remember { mutableStateOf(false) }

    val currencySym = StoreRepository.currencyLabel(savedSettings.currency, store.currencies)

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uriToBase64Png(context, uri, 640)?.let { b64 ->
                draft = draft.copy(logoBase64 = b64)
            } ?: StoreRepository.showToast("تعذر قراءة صورة الشعار")
        }
    }
    val signPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uriToBase64Png(context, uri, 480)?.let { b64 ->
                draft = draft.copy(signatureBase64 = b64)
            } ?: StoreRepository.showToast("تعذر قراءة صورة التوقيع")
        }
    }
    val stampPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uriToBase64Png(context, uri, 480)?.let { b64 ->
                draft = draft.copy(stampBase64 = b64)
            } ?: StoreRepository.showToast("تعذر قراءة صورة الختم")
        }
    }

    val currentDocOption = DOC_TYPE_OPTIONS.firstOrNull { it.key == docType } ?: DOC_TYPE_OPTIONS.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF3F6FA))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DesignerNavy)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("doc_designer_back")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = Color.White
                )
            }
            Text(
                text = "تصميم المستندات والمعاينة",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f)
            )
        }

        // Sticky Live Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFE9EEF5))
        ) {
            DocumentDesignerPreview(
                design = draft,
                storeSettings = savedSettings,
                docType = docType,
                subType = subType,
                currencySymbol = currencySym
            )
        }

        // Document Type & Sub-Type Selector Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Main Doc Types
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DOC_TYPE_OPTIONS.forEach { opt ->
                        val active = opt.key == docType
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    docType = opt.key
                                    subType = opt.subTypes.first().first
                                }
                                .testTag("doc_type_${opt.key}"),
                            shape = RoundedCornerShape(22.dp),
                            color = if (active) DesignerNavy else Color.White,
                            border = BorderStroke(1.dp, if (active) DesignerNavy else DesignerBorderGray)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    opt.label,
                                    color = if (active) Color.White else Color(0xFF1F2937),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
                // Sub-types + PDF / Image toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    currentDocOption.subTypes.forEach { (sKey, sLbl) ->
                        val active = subType == sKey
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { subType = sKey },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) DesignerNavy else Color.White,
                            border = BorderStroke(1.dp, if (active) DesignerNavy else DesignerBorderGray)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    sLbl,
                                    color = if (active) Color.White else Color(0xFF374151),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    VerticalDivider(modifier = Modifier.height(24.dp), color = DesignerBorderGray)
                    listOf("pdf" to "PDF", "image" to "صورة").forEach { (fmt, lbl) ->
                        val active = draft.outputFormat == fmt
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { draft = draft.copy(outputFormat = fmt) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) DesignerNavy else Color.White,
                            border = BorderStroke(1.dp, if (active) DesignerNavy else DesignerBorderGray)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    lbl,
                                    color = if (active) Color.White else Color(0xFF374151),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable 9 Accordion Sections
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFE7ECF2)
            ) {
                Text(
                    text = "هذه الإعدادات تُطبَّق على جميع مستندات الطباعة بعد الحفظ، والمعاينة لا تغيّر أي طباعة قبل الحفظ.",
                    fontSize = 12.sp,
                    color = Color(0xFF475569),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            SectionTemplates(
                design = draft,
                docType = docType,
                expanded = expandedSection == 1,
                onToggle = { expandedSection = if (expandedSection == 1) 0 else 1 },
                onUpdate = { draft = it }
            )
            SectionPaperOutput(
                design = draft,
                printPaper = paper,
                printOrientation = orientation,
                expanded = expandedSection == 2,
                onToggle = { expandedSection = if (expandedSection == 2) 0 else 2 },
                onPaperChange = { paper = it },
                onOrientationChange = { orientation = it },
                onUpdate = { draft = it }
            )
            SectionHeaderLogo(
                design = draft,
                expanded = expandedSection == 3,
                onToggle = { expandedSection = if (expandedSection == 3) 0 else 3 },
                onPickLogo = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onUpdate = { draft = it }
            )
            SectionFonts(
                design = draft,
                expanded = expandedSection == 4,
                onToggle = { expandedSection = if (expandedSection == 4) 0 else 4 },
                onUpdate = { draft = it }
            )
            SectionDataDisplay(
                design = draft,
                expanded = expandedSection == 5,
                onToggle = { expandedSection = if (expandedSection == 5) 0 else 5 },
                onUpdate = { draft = it }
            )
            SectionLabels(
                design = draft,
                expanded = expandedSection == 6,
                onToggle = { expandedSection = if (expandedSection == 6) 0 else 6 },
                onUpdate = { draft = it }
            )
            SectionSignatures(
                design = draft,
                docType = docType,
                expanded = expandedSection == 7,
                onToggle = { expandedSection = if (expandedSection == 7) 0 else 7 },
                onPickSignature = { signPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onPickStamp = { stampPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onOpenDrawPad = { showDrawPad = true },
                onUpdate = { draft = it }
            )
            SectionFooter(
                design = draft,
                expanded = expandedSection == 8,
                onToggle = { expandedSection = if (expandedSection == 8) 0 else 8 },
                onUpdate = { draft = it }
            )
            SectionFrameWatermark(
                design = draft,
                expanded = expandedSection == 9,
                onToggle = { expandedSection = if (expandedSection == 9) 0 else 9 },
                onUpdate = { draft = it }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Sticky Bottom Bar: حفظ | فتح PDF | إلغاء
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        StoreRepository.update { st ->
                            st.settings.printPaper = paper
                            st.settings.printOrientation = orientation
                            st.settings.printDate = draft.showPrintDate
                            st.settings.printTime = draft.showPrintTime
                            st.settings.docDesign = draft.copy(
                                customByDoc = draft.customByDoc.mapValues { it.value.copy() }.toMutableMap(),
                                docNotes = draft.docNotes.toMutableMap()
                            )
                        }
                        StoreRepository.showToast("تم حفظ إعدادات تصميم المستندات")
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DesignerNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("doc_designer_save")
                ) {
                    Text("حفظ", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                OutlinedButton(
                    onClick = {
                        val previewSettings = savedSettings.copy(
                            printPaper = paper,
                            printOrientation = orientation,
                            printDate = draft.showPrintDate,
                            printTime = draft.showPrintTime,
                            docDesign = draft
                        )
                        val title = currentDocOption.subTypes.firstOrNull { it.first == subType }?.second ?: "معاينة المستند"
                        val html = PrintHtmlTemplates.buildDesignerSampleHtml(
                            store = store.copy(settings = previewSettings),
                            docType = docType,
                            title = title
                        )
                        AndroidActions.printHtml(context, title, html, previewSettings)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DesignerNavy),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("doc_designer_pdf")
                ) {
                    Text("فتح PDF", color = DesignerNavy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                OutlinedButton(
                    onClick = onClose,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DesignerBorderGray),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("doc_designer_cancel")
                ) {
                    Text("إلغاء", color = Color(0xFF374151), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }

    if (showDrawPad) {
        SignaturePadDialog(
            onDismiss = { showDrawPad = false },
            onSaveBase64 = { b64 -> draft = draft.copy(signatureBase64 = b64) }
        )
    }
}
