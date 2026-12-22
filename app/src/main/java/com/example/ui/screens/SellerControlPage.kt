package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.PrintHtmlBusinessTemplates
import com.example.ui.formatDmySlash
import kotlin.math.abs

private val CtlNavyBar = Color(0xFF0B3B73)
private val CtlNavyDark = Color(0xFF072A55)
private val CtlPageBg = Color(0xFFEBF0F6)
private val CtlPillBlue = Color(0xFF0E4F94)
private val CtlBorder = Color(0xFFB8C7DB)
private val BranchGreen = Color(0xFF2E7D32)
private val BranchRed = Color(0xFFC0392B)

internal val CTL_TYPES = mapOf(
    "sales" to "عليكم",
    "p1" to "أرباح وسحوبات 1",
    "p2" to "أرباح وسحوبات 2"
)

internal val CTL_TITLES = mapOf(
    "sales" to "حوالات المبيعات",
    "p1" to "الأرباح والسحوبات - قسم المورد",
    "p2" to "الأرباح والسحوبات - قسم البياع"
)

private data class ControlRow(
    val date: String,
    val type: String,
    val amount: Double,
    val debit: Double,
    val credit: Double,
    val note: String,
    val pending: Boolean,
    val groupId: String? = null,
    val balance: Double = 0.0
)

@Composable
fun SellerControlPage(
    customer: Account,
    store: YafaceStore,
    kind: String,
    onBack: () -> Unit,
    onOpenRemit: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val baseCur = store.settings.currency.ifBlank { "ريال يمني" }
    val money: (Double) -> String = { v -> StoreRepository.fmtAmount(v, baseCur) }

    var sortField by remember(kind, customer.id) { mutableStateOf("التاريخ") }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var ctlSort by remember(kind, customer.id) { mutableStateOf("desc") }
    var periodFilter by remember(kind, customer.id) { mutableStateOf("all") } // "all", "monthly", "yearly"
    var showPrevBalance by remember(kind, customer.id) { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var pendingPostTarget by remember { mutableStateOf<ControlRow?>(null) }
    var showPayProfitDialog by remember { mutableStateOf(false) }

    val typeLabel = CTL_TYPES[kind] ?: ""
    val titleLabel = CTL_TITLES[kind] ?: ""
    val gs = remember(store.dayGroups, customer.id, refreshTick) { StoreRepository.copiedGroupsFor(store, customer) }

    val today = remember { todayIso() }
    val currentMonthPrefix = today.take(7)
    val currentYearPrefix = today.take(4)

    val inPeriod: (String) -> Boolean = { d ->
        when (periodFilter) {
            "monthly" -> d.startsWith(currentMonthPrefix)
            "yearly" -> d.startsWith(currentYearPrefix)
            else -> true
        }
    }

    val allPosted = remember(customer.transactions, kind, refreshTick) {
        val isSales = kind == "sales"
        customer.transactions
            .filter { t ->
                t.kind == kind ||
                    (isSales && (t.type == "حوالات المبيعات" || t.type == "حوالة من الصندوق")) ||
                    (t.kind.isBlank() && t.type == typeLabel)
            }
            .map { t ->
                val v = abs(t.debit - t.credit)
                val rowType = if (isSales || t.type == "تسديد من الأرباح للبياع") {
                    if (t.debit >= t.credit) "لكم" else "عليكم"
                } else {
                    typeLabel
                }
                ControlRow(
                    date = t.date,
                    type = rowType,
                    amount = if (t.debit >= t.credit) v else -v,
                    debit = t.debit,
                    credit = t.credit,
                    note = listOf(t.note, t.ref).filter { it.isNotBlank() }.distinct().joinToString(" — "),
                    pending = false
                )
            }
    }

    val prevBalance = remember(allPosted, periodFilter, currentMonthPrefix, currentYearPrefix) {
        when (periodFilter) {
            "monthly" -> round2(allPosted.filter { it.date < "$currentMonthPrefix-01" }.sumOf { it.debit - it.credit })
            "yearly" -> round2(allPosted.filter { it.date < "$currentYearPrefix-01-01" }.sumOf { it.debit - it.credit })
            else -> 0.0
        }
    }

    val posted = remember(allPosted, periodFilter) { allPosted.filter { inPeriod(it.date) } }

    val pending = remember(gs, customer, store, kind, periodFilter, refreshTick) {
        gs.filter { g -> customer.postedBranch["${kind}_${g.id}"] != true }
            .mapNotNull { g ->
                val a = StoreRepository.sellerControlAmount(kind, StoreRepository.calcSellerTransfer(store, customer, g))
                if (a.amount > 0.0) {
                    val d = if (a.isDebit) a.amount else 0.0
                    val cr = if (a.isDebit) 0.0 else a.amount
                    ControlRow(
                        date = g.end.ifBlank { todayIso() },
                        type = "$typeLabel (معلّق)",
                        amount = if (a.isDebit) a.amount else -a.amount,
                        debit = d,
                        credit = cr,
                        note = g.name,
                        pending = true,
                        groupId = g.id
                    )
                } else null
            }
            .filter { inPeriod(it.date) }
    }

    val sumD = remember(posted) { round2(posted.sumOf { it.debit }) }
    val sumC = remember(posted) { round2(posted.sumOf { it.credit }) }
    val netBalance = round2((if (showPrevBalance) prevBalance else 0.0) + sumD - sumC)

    val shownRows = remember(posted, pending, ctlSort, sortField, showPrevBalance, prevBalance) {
        var run = if (showPrevBalance) prevBalance else 0.0
        val computed = (posted + pending)
            .sortedWith(compareBy<ControlRow> { it.date }.thenBy { if (it.pending) 1 else 0 })
            .map { r ->
                if (!r.pending) {
                    run = round2(run + r.debit - r.credit)
                    r.copy(balance = run)
                } else r
            }
        val sorted = when (sortField) {
            "المبلغ" -> computed.sortedBy { abs(it.amount) }
            "النوع" -> computed.sortedBy { it.type }
            else -> computed.sortedBy { it.date }
        }
        if (ctlSort == "asc") sorted else sorted.reversed()
    }

    val printNow: () -> Unit = {
        val html = PrintHtmlBusinessTemplates.buildSellerControlPageHtml(
            store = store,
            customer = customer,
            kind = kind,
            titleLabel = titleLabel,
            sumD = sumD,
            sumC = sumC,
            rows = shownRows.map { r ->
                PrintHtmlBusinessTemplates.CtlPrintRow(
                    date = r.date,
                    type = r.type,
                    amount = r.amount,
                    note = r.note,
                    pending = r.pending,
                    balance = r.balance
                )
            }
        )
        AndroidActions.printHtml(context, "${customer.name} — $titleLabel", html, store.settings)
    }

    val postAllPending: () -> Unit = {
        val count = StoreRepository.postAllPendingSellerControl(customer.id, kind)
        if (count > 0) StoreRepository.showToast("تم ترحيل $count مجموعة إلى حساب البياع")
        else StoreRepository.showToast("لا توجد مبالغ معلّقة للترحيل")
        refreshTick++
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CtlPageBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Navy Bar matching Screenshots 3, 4, 5
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(CtlNavyBar, CtlNavyDark)))
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CtlHeaderIconBtn(Icons.AutoMirrored.Filled.ArrowBack, "رجوع", "control_page_back_button", onBack)
                Text(
                    text = titleLabel,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )
                CtlHeaderIconBtn(Icons.Default.Edit, "تسديد من الأرباح", "ctl_icon_edit") {
                    if (kind == "p1") StoreRepository.showToast("الزر سيفتح قريباً")
                    else showPayProfitDialog = true
                }
                CtlHeaderIconBtn(Icons.Default.Check, "ترحيل المعلّق", "control_page_post_all_button", postAllPending)
                CtlHeaderIconBtn(Icons.Default.Print, "طباعة", "control_page_print_button", printNow)
                CtlHeaderIconBtn(Icons.Default.SwapHoriz, "تحويل", "ctl_icon_transfer") {
                    if (kind == "p1") StoreRepository.showToast("الزر سيفتح قريباً")
                    else showPayProfitDialog = true
                }
                CtlHeaderIconBtn(Icons.Default.Sync, "تحديث", "ctl_icon_sync") {
                    refreshTick++
                    StoreRepository.showToast("تم التحديث")
                }
            }

            // Scrollable main content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .padding(bottom = 86.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sort Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CtlBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("ترتيب حسب:", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 42.dp)
                                    .clickable { sortMenuOpen = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFF94A3B8))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(sortField, fontSize = 12.5.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold)
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF475569))
                                }
                            }
                            DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                listOf("التاريخ", "المبلغ", "النوع").forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            sortField = option
                                            sortMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                        CtlTogglePill("تنازلي", ctlSort == "desc") { ctlSort = "desc" }
                        CtlTogglePill("تصاعدي", ctlSort == "asc") { ctlSort = "asc" }
                    }
                }

                // Filter Card: رصيد سابق + سنوي / شهري / الكل
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CtlBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { showPrevBalance = !showPrevBalance }
                        ) {
                            Checkbox(
                                checked = showPrevBalance,
                                onCheckedChange = { showPrevBalance = it },
                                colors = CheckboxDefaults.colors(checkedColor = CtlNavyBar)
                            )
                            Text("رصيد سابق", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CtlTogglePill("سنوي", periodFilter == "yearly") { periodFilter = "yearly" }
                            CtlTogglePill("شهري", periodFilter == "monthly") { periodFilter = "monthly" }
                            CtlTogglePill("الكل", periodFilter == "all") { periodFilter = "all" }
                        }
                    }
                }

                // 4-Column Navy-Header Card Table
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CtlBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CtlNavyBar)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("النوع", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("المبلغ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("التفصيل", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
                            Text("الرصيد التراكمي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                        }

                        if (shownRows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا توجد معاملات مسجلة في هذه الفترة",
                                    color = Color(0xFF64748B),
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            if (showPrevBalance && prevBalance != 0.0) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF1F5F9))
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("رصيد سابق", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                    Text("—", fontSize = 11.5.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                                    Text("ما قبل الفترة", fontSize = 11.5.sp, color = Color(0xFF475569), modifier = Modifier.weight(1.4f), textAlign = TextAlign.Center)
                                    Text(money(prevBalance), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = CtlNavyBar, modifier = Modifier.weight(1.1f), textAlign = TextAlign.Center)
                                }
                                HorizontalDivider(color = Color(0xFFE2E8F0))
                            }

                            shownRows.forEachIndexed { idx, r ->
                                val rowBg = if (idx % 2 == 1) Color(0xFFF8FAFC) else Color.White
                                val valueColor = when {
                                    r.debit > r.credit -> BranchGreen
                                    r.credit > r.debit -> BranchRed
                                    else -> Color(0xFF1E293B)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .alpha(if (r.pending) 0.72f else 1f)
                                        .clickable(enabled = r.pending && r.groupId != null) {
                                            pendingPostTarget = r
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(r.type, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = valueColor, textAlign = TextAlign.Center)
                                        Text(formatDmySlash(r.date), fontSize = 9.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                                    }
                                    Text(
                                        text = money(abs(r.amount)),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = valueColor,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = r.note.ifBlank { "—" },
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF334155),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1.4f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (r.pending) "—" else money(r.balance),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (r.pending) Color(0xFF64748B) else CtlNavyBar,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                                HorizontalDivider(color = Color(0xFFE2E8F0))
                            }
                        }
                    }
                }
            }

            // Bottom Floating Action Pills + Navy Totals Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (kind) {
                        "sales" -> {
                            CtlFloatingPill(
                                text = "تسديد من الأرباح للبياع",
                                testTag = "sales_pay_profit_btn",
                                modifier = Modifier.weight(1.3f)
                            ) { showPayProfitDialog = true }
                            CtlFloatingPill(
                                text = "استلام من بياع",
                                testTag = "sales_receive_seller_btn",
                                modifier = Modifier.weight(1f)
                            ) { onOpenRemit("customer") }
                        }

                        "p1" -> {
                            CtlFloatingPill(
                                text = "إرسال ربح المورد",
                                testTag = "p1_send_supplier_profit_btn"
                            ) { StoreRepository.showToast("الزر سيفتح قريباً") }
                        }

                        "p2" -> {
                            CtlFloatingPill(
                                text = "استلام من بياع",
                                testTag = "p2_receive_seller_btn",
                                modifier = Modifier.weight(1f)
                            ) { onOpenRemit("customer") }
                            CtlFloatingPill(
                                text = "تسديد من الأرباح للبياع",
                                testTag = "p2_pay_profit_btn",
                                modifier = Modifier.weight(1.2f)
                            ) { showPayProfitDialog = true }
                            CtlFloatingPill(
                                text = "إرسال إلى ربح البياع",
                                testTag = "p2_send_seller_profit_btn",
                                modifier = Modifier.weight(1.1f)
                            ) { StoreRepository.showToast("الزر سيفتح قريباً") }
                        }
                    }
                }

                // Bottom Navy Totals Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CtlNavyBar)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "لكم: ${money(sumD)}",
                            color = Color(0xFF86EFAC),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "عليكم: ${money(sumC)}",
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "الرصيد: ${money(netBalance)}",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // Internal Transfer Dialog: تسديد من الأرباح للبياع (sales = لكم +, p2 = عليكم -)
    if (showPayProfitDialog) {
        var amtStr by remember { mutableStateOf("") }
        var noteStr by remember { mutableStateOf("") }
        var dateStr by remember { mutableStateOf(todayIso()) }

        AlertDialog(
            onDismissRequest = { showPayProfitDialog = false },
            title = { Text("تسديد من الأرباح للبياع", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "تحويل بين «حوالات المبيعات» و«الأرباح والسحوبات - قسم البياع»:\n• يسجّل في حوالات المبيعات: لكم (+)\n• يسجّل في الأرباح والسحوبات قسم البياع: عليكم (−)",
                        fontSize = 12.sp,
                        color = Color(0xFF475569),
                        lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value = amtStr,
                        onValueChange = { amtStr = it.toEnglishDigits() },
                        label = { Text("المبلغ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pay_profit_amount_input")
                    )
                    OutlinedTextField(
                        value = noteStr,
                        onValueChange = { noteStr = it.toEnglishDigits() },
                        label = { Text("البيان / ملاحظة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    VoucherDatePickerField(
                        label = "التاريخ",
                        dateIso = dateStr,
                        onDateSelected = { dateStr = it },
                        useCreamStyle = false,
                        testTag = "pay_profit_date"
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CtlNavyBar),
                    modifier = Modifier.testTag("pay_profit_confirm_btn"),
                    onClick = {
                        val amt = amtStr.toDoubleOrNull() ?: 0.0
                        val err = StoreRepository.paySellerProfitToSales(
                            customerId = customer.id,
                            amount = amt,
                            note = noteStr,
                            date = dateStr
                        )
                        if (err != null) {
                            StoreRepository.showToast(err)
                        } else {
                            refreshTick++
                            showPayProfitDialog = false
                            StoreRepository.showToast("تم التحويل: لكم في حوالات المبيعات وعليكم في أرباح البياع")
                        }
                    }
                ) { Text("تنفيذ التحويل") }
            },
            dismissButton = {
                TextButton(onClick = { showPayProfitDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Single pending group post confirmation
    pendingPostTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPostTarget = null },
            title = { Text("ترحيل مجموعة معلّقة") },
            text = {
                Text("هل تريد ترحيل \"${target.note}\" بمبلغ ${money(abs(target.amount))} إلى حساب ${customer.name}؟")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CtlNavyBar),
                    onClick = {
                        val gid = target.groupId
                        if (gid != null) {
                            val err = StoreRepository.postSellerControl(customer.id, kind, gid)
                            if (err != null) StoreRepository.showToast(err)
                            else {
                                refreshTick++
                                StoreRepository.showToast("تم الترحيل إلى حساب البياع")
                            }
                        }
                        pendingPostTarget = null
                    }
                ) { Text("ترحيل") }
            },
            dismissButton = {
                TextButton(onClick = { pendingPostTarget = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun CtlHeaderIconBtn(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun CtlTogglePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) CtlNavyBar else Color.White,
        border = BorderStroke(1.dp, if (active) CtlNavyBar else Color(0xFF94A3B8))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (active) Color.White else Color(0xFF1E293B),
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CtlFloatingPill(
    text: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(26.dp),
        color = CtlPillBlue,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TableCellHeader(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign = TextAlign.Start) {
    Text(
        text = text,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        modifier = Modifier.width(width)
    )
}
