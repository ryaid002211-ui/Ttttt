package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.AndroidActions
import com.example.ui.DayGroupAndDaySelector
import com.example.ui.LpBoxButton
import com.example.ui.LpBoxDialog
import com.example.ui.PrintHtmlBusinessTemplates
import com.example.ui.YafaceDropdown
import com.example.ui.arabicDayNameFromDate
import com.example.ui.formatDmySlash
import com.example.ui.theme.AccountBlueEnd
import com.example.ui.theme.AccountBlueStart
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.LedgerTableHeaderBlue
import com.example.ui.theme.LpPressHighlight
import com.example.ui.theme.RedDanger

@Composable
fun ExpenseInvoiceScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val base = store.settings.currency
    val selectableTypes = store.expenseAccounts.filter { it.fixed.isBlank() }

    var date by remember { mutableStateOf(todayIso()) }
    var selectedDayId by remember { mutableStateOf(store.warehouses.firstOrNull()?.id ?: 1L) }
    var selectedType by remember { mutableStateOf(selectableTypes.firstOrNull()) }
    var selectedOwner by remember { mutableStateOf(store.expenseOwners.firstOrNull()) }
    val currentType = selectableTypes.find { it.id == selectedType?.id } ?: selectableTypes.firstOrNull()
    val currentOwner = store.expenseOwners.find { it.id == selectedOwner?.id } ?: store.expenseOwners.firstOrNull()
    val currentDayId = if (store.warehouses.any { it.id == selectedDayId }) selectedDayId else (store.warehouses.firstOrNull()?.id ?: selectedDayId)
    var note by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    val draft = remember { mutableStateListOf<ExpenseInvoiceLine>() }

    val draftTotal = round2(draft.sumOf { it.amount })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VoucherDatePickerField(
                    label = "تاريخ الفاتورة",
                    dateIso = date,
                    onDateSelected = { date = it },
                    useCreamStyle = false,
                    testTag = "expense_invoice_date"
                )
                DayGroupAndDaySelector(store.dayGroups, store.warehouses, currentDayId, { selectedDayId = it })
                HorizontalDivider()

                if (store.expenseOwners.isEmpty()) {
                    Text(
                        "تنبيه: أضف حساباً واحداً على الأقل من «حسابات المصروفات للعمال والمواد» أولاً.",
                        color = RedDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YafaceDropdown(
                        label = "نوع المصروف",
                        items = selectableTypes,
                        selected = currentType,
                        itemLabel = { it.name },
                        onSelect = { selectedType = it },
                        modifier = Modifier.weight(1f)
                    )
                    YafaceDropdown(
                        label = "اختيار الحساب",
                        items = store.expenseOwners,
                        selected = currentOwner,
                        itemLabel = { it.name },
                        onSelect = { selectedOwner = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = note, onValueChange = { note = it.toEnglishDigits() },
                        label = { Text("البيان") }, modifier = Modifier.weight(1.2f), singleLine = true
                    )
                    OutlinedTextField(
                        value = amountStr, onValueChange = { amountStr = it.toEnglishDigits() },
                        label = { Text("المبلغ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.9f), singleLine = true
                    )
                }
                Button(
                    onClick = {
                        val acc = currentType ?: run { StoreRepository.showToast("أضف نوع مصروف أولاً"); return@Button }
                        val owner = currentOwner ?: run { StoreRepository.showToast("أضف حساباً من حسابات العمال والمواد أولاً"); return@Button }
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (amt <= 0.0) { StoreRepository.showToast("أدخل مبلغاً صحيحاً"); return@Button }
                        draft.add(ExpenseInvoiceLine(acc.id, acc.name, owner.id, owner.name, note.trim(), amt))
                        amountStr = ""; note = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("＋ إضافة البند") }

                if (draft.isNotEmpty()) {
                    HorizontalDivider()
                    draft.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${line.category} — ${line.ownerName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (line.note.isNotBlank()) Text(line.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(StoreRepository.fmtAmount(line.amount, base), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            IconButton(onClick = { draft.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = RedDanger)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("إجمالي فاتورة المصروفات (${draft.size})", fontWeight = FontWeight.Bold)
                        Text(StoreRepository.fmtAmount(draftTotal, base), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { draft.clear() }, modifier = Modifier.weight(1f)) { Text("تفريغ البنود") }
                    Button(
                        onClick = {
                            if (draft.isEmpty()) { StoreRepository.showToast("أضف بنداً واحداً على الأقل"); return@Button }
                            val id = "EXI-${System.currentTimeMillis().toString().takeLast(6)}"
                            StoreRepository.update { st ->
                                st.expenseInvoices.add(
                                    ExpenseInvoice(id, "", date, currentDayId, draftTotal, draft.map { it.copy() }.toMutableList())
                                )
                                draft.forEach { l ->
                                    st.expenseOwners.find { it.id == l.ownerId }?.let { o ->
                                        o.balance = round2(o.balance + l.amount)
                                        o.transactions.add(
                                            AccountTxn(id, date, "فاتورة مصروفات", l.note.ifBlank { l.category }, l.amount, 0.0, o.balance, "")
                                        )
                                    }
                                }
                            }
                            draft.clear()
                            StoreRepository.showToast("تم حفظ فاتورة المصروفات وترحيلها للحسابات")
                        },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenSuccess)
                    ) { Text("حفظ فاتورة المصروفات كاملة", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpensesScreen(
    onOpenExpenseInvoice: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val store by StoreRepository.store.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val base = store.settings.currency

    var showAddAcc by remember { mutableStateOf(false) }
    var openDayId by remember { mutableStateOf<Long?>(null) }
    var lpExpAcc by remember { mutableStateOf<ExpenseAccount?>(null) }
    var lpExpMode by remember { mutableStateOf("menu") } // "menu", "rename", "delete"

    val totalExp = round2(store.expenseInvoices.sumOf { it.total })
    val groupedByDay = store.expenseInvoices.groupBy { it.dayId }
    val editableAccounts = store.expenseAccounts.filter { it.fixed.isBlank() }
    val allInvoiceLines = store.expenseInvoices.flatMap { inv -> inv.lines.map { inv.id to it } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top action buttons matching screenshot: رجوع | + حساب مصروف | + فاتورة مصروفات
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpenseTopActionButton(
                    text = "← رجوع",
                    onClick = onBack,
                    modifier = Modifier.testTag("expenses_back_button")
                )
                ExpenseTopActionButton(
                    text = "+ حساب مصروف",
                    onClick = { showAddAcc = true },
                    modifier = Modifier.testTag("expenses_add_account_button")
                )
                ExpenseTopActionButton(
                    text = "+ فاتورة مصروفات",
                    onClick = onOpenExpenseInvoice,
                    modifier = Modifier.testTag("expenses_add_invoice_button")
                )
            }
        }

        // Two gold-bordered summary cards matching screenshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpenseSummaryCard(
                    label = "إجمالي الأرصدة",
                    value = StoreRepository.fmtAmount(totalExp, base),
                    modifier = Modifier.weight(1f)
                )
                ExpenseSummaryCard(
                    label = "عدد الفواتير",
                    value = "${store.expenseInvoices.size}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Balances by account table card matching screenshot
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, GoldBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "الأرصدة حسب الحساب",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        // Table header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(AccountBlueStart, LedgerTableHeaderBlue)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الحساب",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1.9f)
                            )
                            Text(
                                text = "عدد الفواتير",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1.1f)
                            )
                            Text(
                                text = "الرصيد",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.5f)
                            )
                        }

                        if (editableAccounts.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا توجد حسابات مصروفات",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            editableAccounts.forEachIndexed { idx, acc ->
                                val accPairs = allInvoiceLines.filter { it.second.accountId == acc.id }
                                val invCount = accPairs.map { it.first }.toSet().size
                                val sum = round2(accPairs.sumOf { it.second.amount })
                                val isHl = lpExpAcc?.id == acc.id
                                val rowBg = when {
                                    isHl -> LpPressHighlight
                                    idx % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .combinedClickable(
                                            onClick = {
                                                lpExpMode = "menu"
                                                lpExpAcc = acc
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                lpExpMode = "menu"
                                                lpExpAcc = acc
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = acc.name,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.9f)
                                    )
                                    Text(
                                        text = "$invCount",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        text = StoreRepository.fmtAmount(sum, base),
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1.5f)
                                    )
                                }
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                            }
                        }

                        // Table total row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الإجمالي",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1.9f)
                            )
                            Text(
                                text = "${store.expenseInvoices.size}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1.1f)
                            )
                            Text(
                                text = StoreRepository.fmtAmount(totalExp, base),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.5f)
                            )
                        }
                    }
                }
            }
        }

        // Expense invoices ledger card matching screenshot
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, GoldBorder),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "سجل فواتير المصروفات",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (groupedByDay.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "لا توجد فواتير مصروفات",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        groupedByDay.entries.forEach { (dayId, invs) ->
                            val countLines = invs.sumOf { it.lines.size }
                            val firstDate = invs.firstOrNull()?.date.orEmpty()
                            val dayTitle = if (firstDate.isNotBlank()) {
                                arabicDayNameFromDate(firstDate)
                            } else {
                                StoreRepository.dayName(store, dayId)
                            }
                            val daySubtitle = if (firstDate.isNotBlank()) {
                                "${formatDmySlash(firstDate)}، عدد المعاملات: $countLines"
                            } else {
                                "عدد المعاملات: $countLines"
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(AccountBlueStart, AccountBlueEnd)
                                        )
                                    )
                                    .clickable { openDayId = dayId }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = dayTitle,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = daySubtitle,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAcc) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAcc = false },
            title = { Text("إضافة حساب مصروف") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it.toEnglishDigits() }, label = { Text("اسم الحساب *") }) },
            confirmButton = {
                Button(onClick = {
                    val err = StoreRepository.addExpenseAccount(name)
                    if (err != null) {
                        StoreRepository.showToast(err)
                    } else {
                        showAddAcc = false
                        StoreRepository.showToast("تمت إضافة الحساب")
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddAcc = false }) { Text("إلغاء") } }
        )
    }

    if (openDayId != null) {
        val invs = groupedByDay[openDayId].orEmpty()
        AlertDialog(
            onDismissRequest = { openDayId = null },
            title = { Text("كشف مصروفات: ${StoreRepository.dayName(store, openDayId!!)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    invs.flatMap { inv -> inv.lines.map { inv.date to it } }.forEach { (d, l) ->
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${l.category} — ${l.ownerName}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(StoreRepository.fmt(l.amount), color = RedDanger, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                Text("$d ${if (l.note.isNotBlank()) "— ${l.note}" else ""}", fontSize = 11.sp)
                            }
                        }
                    }
                    HorizontalDivider()
                    Text("الإجمالي: ${StoreRepository.fmtAmount(invs.sumOf { it.total }, base)}", fontWeight = FontWeight.ExtraBold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dayId = openDayId ?: return@Button
                        val html = PrintHtmlBusinessTemplates.buildExpenseDayHtml(store, dayId, invs)
                        AndroidActions.printHtml(context, "كشف مصروفات ${StoreRepository.dayName(store, dayId)}", html, store.settings)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("expense_day_print_button")
                ) { Text("🖨️ طباعة") }
            },
            dismissButton = {
                TextButton(
                    onClick = { openDayId = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إغلاق") }
            }
        )
    }

    // Long-press #lpBox menu for Expense Accounts (ui.js lines 214-229)
    lpExpAcc?.let { acc ->
        when (lpExpMode) {
            "menu" -> LpBoxDialog(
                title = acc.name,
                onDismiss = { lpExpAcc = null },
                buttons = listOf(
                    LpBoxButton("🖨️ طباعة كشف الحساب", "primary") {
                        val html = PrintHtmlBusinessTemplates.buildExpenseAccountDetailHtml(store, acc)
                        AndroidActions.printHtml(context, "كشف حساب المصروفات — ${acc.name}", html, store.settings)
                        lpExpAcc = null
                    },
                    LpBoxButton("تعديل اسم الحساب", "primary") { lpExpMode = "rename" },
                    LpBoxButton("مسح الحساب", "secondary") {
                        val used = store.expenseInvoices.any { i -> i.lines.any { it.accountId == acc.id } } ||
                            store.operatingExpenses.any { it.accountId == acc.id }
                        if (used) {
                            StoreRepository.showToast("لا يمكن مسح الحساب لأنه يحمل سندات")
                            lpExpAcc = null
                        } else {
                            lpExpMode = "delete"
                        }
                    }
                )
            )
            "rename" -> {
                var newName by remember(acc.id) { mutableStateOf(acc.name) }
                LpBoxDialog(
                    title = "تعديل اسم الحساب",
                    onDismiss = { lpExpAcc = null },
                    buttons = listOf(
                        LpBoxButton("حفظ", "green") {
                            val err = StoreRepository.renameExpenseAccount(acc.id, newName)
                            if (err != null) StoreRepository.showToast(err)
                            else {
                                StoreRepository.showToast("تم تعديل اسم الحساب")
                                lpExpAcc = null
                            }
                        }
                    )
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.toEnglishDigits() },
                        label = { Text("اسم الحساب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            "delete" -> LpBoxDialog(
                title = "تأكيد مسح: ${acc.name}",
                onDismiss = { lpExpAcc = null },
                buttons = listOf(
                    LpBoxButton("نعم، امسح", "danger") {
                        val err = StoreRepository.deleteExpenseAccount(acc.id)
                        if (err != null) StoreRepository.showToast(err)
                        else StoreRepository.showToast("تم مسح الحساب")
                        lpExpAcc = null
                    }
                )
            )
        }
    }
}

@Composable
private fun ExpenseTopActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = AccountBlueStart,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExpenseSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, GoldBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

