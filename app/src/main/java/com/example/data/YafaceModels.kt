package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.round

fun String.toEnglishDigits(): String {
    if (isEmpty()) return this
    var changed = false
    for (ch in this) {
        if (ch in '\u0660'..'\u0669' || ch in '\u06F0'..'\u06F9' || ch == '\u066B') {
            changed = true
            break
        }
    }
    if (!changed) return this
    val sb = StringBuilder(length)
    for (ch in this) {
        sb.append(
            when (ch) {
                in '\u0660'..'\u0669' -> ('0' + (ch - '\u0660'))
                in '\u06F0'..'\u06F9' -> ('0' + (ch - '\u06F0'))
                '\u066B' -> '.'
                else -> ch
            }
        )
    }
    return sb.toString()
}

fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun nowLabel(): String = SimpleDateFormat("yyyy-MM-dd، HH:mm", Locale.US).format(Date())

fun round2(value: Double): Double = round(value * 100.0) / 100.0

fun defaultMeasureUnits(): MutableList<String> = mutableListOf(
    "حبة", "كرتون", "كيلو", "جرام", "لتر", "علبة", "كيس", "قطعة", "متر"
)

fun createSeedStore(): YafaceStore = YafaceStore(
    settings = StoreSettings(),
    currencies = mutableListOf(
        CurrencyItem("يمني قديم", 1.0),
        CurrencyItem("يمني جديد", 1.0)
    ),
    measureUnits = defaultMeasureUnits(),
    dayGroups = mutableListOf(),
    warehouses = mutableListOf(),
    items = mutableListOf(),
    itemGroups = mutableListOf(),
    customerFolders = mutableListOf(),
    supplierFolders = mutableListOf(),
    expenseOwnerFolders = mutableListOf(),
    rentOwnerFolders = mutableListOf(),
    customers = mutableListOf(),
    suppliers = mutableListOf(),
    expenseOwners = mutableListOf(),
    rentOwners = mutableListOf(),
    cashboxes = mutableListOf(
        Cashbox(id = 1L, name = "صندوق الشمال (يمني قديم)", opening = 0.0, scope = "main"),
        Cashbox(id = 2L, name = "صندوق الجنوب (يمني جديد)", opening = 0.0, scope = "south")
    ),
    expenseAccounts = mutableListOf()
)

data class StoreSettings(
    var store: String = "متجري",
    var owner: String = "المالك",
    var phone: String = "",
    var address: String = "",
    var email: String = "",
    var profileNote: String = "",
    var currency: String = "يمني قديم",
    var southCurrency: String = "يمني جديد",
    var opening: Boolean = true,
    var negative: Boolean = true,
    var language: String = "ar",
    var themeColor: String = "emerald",
    var frameColor: String = "",
    var frameShape: String = "rounded",
    var frameWidth: String = "normal",
    var frameStyle: String = "solid",
    var buttonShape: String = "rounded",
    var backgroundEnabled: Boolean = true,
    var shadows: Boolean = true,
    var darkMode: Boolean = false,
    var compactUi: Boolean = false,
    var fontFamily: String = "Cairo",
    var fontWeight: String = "Normal",
    var waPhone: String = "",
    var sendInvoiceWhatsApp: Boolean = false,
    var sendPaymentWhatsApp: Boolean = false,
    var printPaper: String = "80mm",
    var printOrientation: String = "portrait",
    var printFont: String = "medium",
    var printColor: String = "black",
    var printStoreHeader: Boolean = true,
    var printDate: Boolean = true,
    var printTime: Boolean = true,
    var printAccountNote: Boolean = true,
    var privateAccountsEnabled: Boolean = false,
    var privateAccountsPrint: Boolean = false,
    var privateAccountsWhatsApp: Boolean = false,
    var appLockEnabled: Boolean = false,
    var fingerprintEnabled: Boolean = false,
    var appPin: String = "",
    var cameraPermission: Boolean = false,
    var notificationsPermission: Boolean = false,
    var storagePermission: Boolean = false,
    var aiEnabled: Boolean = false,
    var lowStockAlerts: Boolean = true,
    var expiryAlerts: Boolean = true,
    var profitAlerts: Boolean = true,
    var gdriveConnected: Boolean = false,
    var gdriveEmail: String = "",
    var gdriveDataEnabled: Boolean = false,
    var gdriveSchedule: String = "daily",
    var gdriveImagesEnabled: Boolean = false,
    var gdriveImagesSchedule: String = "weekly",
    var gdriveWifiOnly: Boolean = true,
    var gdriveBackupOnExit: Boolean = false,
    var youtubeUrl: String = "",
    var termsText: String = "",
    var privacyText: String = "",
    var contactPhone: String = "",
    var contactEmail: String = "",
    var supportPhone: String = "",
    var activated: Boolean = true,
    var activationCode: String = "",
    var deviceId: String = "",
    var docDesign: DocumentDesignSettings = DocumentDesignSettings()
)

data class DocTypeDesignOverride(
    var enabled: Boolean = false,
    var template: String = "colored_borders",
    var layout: String = "classic",
    var tableBorders: String = "horizontal",
    var borderColorMode: String = "brand",
    var cellShape: String = "separated_rounded",
    var cellGap: Double = 4.0,
    var headerFooterStyle: String = "filled",
    var headerTextColor: String = "auto",
    var footerTextColor: String = "auto",
    var altRowShade: Double = 12.0,
    var cellDensity: String = "normal"
)

data class DocumentDesignSettings(
    // 1. Templates & tables
    var template: String = "colored_borders", // classic, grid, modern, soft, simple, colored_borders
    var layout: String = "classic", // classic, cards, receipt, official, simple, stripe, two_col, framed
    var tableBorders: String = "horizontal", // full, horizontal, vertical, light
    var borderColorMode: String = "brand", // current, gray, brand
    var cellShape: String = "separated_rounded", // sharp, soft, separated, separated_rounded
    var cellGap: Double = 4.0,
    var headerFooterStyle: String = "filled", // filled, light, colored_line
    var headerTextColor: String = "auto", // auto or hex
    var footerTextColor: String = "auto", // auto or hex
    var altRowShade: Double = 12.0,
    var cellDensity: String = "normal", // compact, normal, spacious
    var customByDoc: MutableMap<String, DocTypeDesignOverride> = mutableMapOf(),

    // 2. Paper & output
    var outputFormat: String = "pdf", // pdf, image
    var pageMarginMm: Double = 8.0,

    // 3. Header & Logo
    var headerTextColorMode: String = "auto", // auto or hex
    var useFullHeaderImage: Boolean = false,
    var logoBase64: String = "",
    var logoPrintSize: Double = 0.0,
    var showHeaderInfo: Boolean = true,
    var headerStyle: String = "double_line", // classic, prominent, centered, colored_bar, side_card, framed, double_line, simple
    var companyNameSizeDelta: Double = 2.0,
    var infoLineSizeDelta: Double = -1.0,
    var showEnglishInfo: Boolean = true,
    var showTaxNumber: Boolean = false,
    var taxNumber: String = "",
    var showHeaderDivider: Boolean = true,
    var titleBoxWidth: Double = 220.0,
    var titleBoxStyle: String = "auto", // auto, classic_box, colored, colored_rounded, rounded_border, bottom_line
    var headerRowGap: Double = 0.0,
    var headerSpaceAfter: Double = 0.0,
    var headerSpaceBefore: Double = 0.0,
    var nameAr: String = "",
    var addressAr: String = "",
    var contactsText: String = "",
    var nameEn: String = "",
    var addressEn: String = "",

    // 4. Fonts & Colors
    var bodyFont: String = "Tajawal", // Tajawal, Cairo, Tahoma, Arial, Amiri
    var bodyFontSizeDelta: Double = 2.0,
    var bodyLineHeight: Double = 1.2,
    var headerFont: String = "Cairo", // Cairo, Tajawal, Tahoma, Arial, Amiri
    var headerFontSizeDelta: Double = 0.0,
    var headerLineHeight: Double = 1.3,
    var generalTextColor: String = "auto", // auto (#111111) or hex
    var blueTextColor: String = "auto", // auto (#0D47A1) or hex
    var redTextColor: String = "auto", // auto (#C62828) or hex

    // 5. Data Display
    var showPrintTime: Boolean = true,
    var showPrintDate: Boolean = true,
    var showRemainingBalance: Boolean = false,

    // 6. Labels & Texts
    var debitWord: String = "عليكم",
    var creditWord: String = "لكم",
    var receiptFirstLine: String = "لكم مبلغ /",
    var paymentFirstLine: String = "عليكم مبلغ /",

    // 7. Signatures, Stamp & Notes
    var labelOverSignStamp: Boolean = true,
    var signStampPosition: String = "split", // split, right, left, center
    var signStampSideMargin: Double = 0.0,
    var signStampSpaceTop: Double = 0.0,
    var signStampSpaceBottom: Double = 0.0,
    var showTextUnderSign: Boolean = false,
    var showTextUnderStamp: Boolean = false,
    var signNamesGap: Double = 30.0,
    var showSignStampOnInvoices: Boolean = true,
    var showSignStampOnQuotes: String = "sign", // sign, stamp, both, none
    var signLabel1: String = "المستلم",
    var signLabel2: String = "مدير الحسابات",
    var signLabel3: String = "الصندوق",
    var signLabel4: String = "المدير العام",
    var invSignLabel1: String = "المستلم",
    var invSignLabel2: String = "المخازن",
    var invSignLabel3: String = "الصندوق",
    var invSignLabel4: String = "المدير العام",
    var signatureBase64: String = "",
    var stampBase64: String = "",
    var signaturePrintSize: Double = 0.0,
    var stampPrintSize: Double = 0.0,
    var docNotes: MutableMap<String, String> = mutableMapOf(),

    // 8. Footer
    var showFooter: Boolean = true,
    var footerText: String = "",
    var showPageNumbers: Boolean = true,
    var footerFontSize: Double = 10.0,

    // 9. Frame & Watermark
    var frameEnabled: Boolean = false,
    var frameStyle: String = "single", // single, double, rounded, dashed
    var frameThickness: Double = 1.5,
    var frameColorHex: String = "#0D47A1",
    var watermarkEnabled: Boolean = false,
    var watermarkText: String = "",
    var watermarkOpacity: Double = 8.0,
    var watermarkUseLogo: Boolean = false
)

data class CurrencyItem(
    var name: String,
    var rate: Double,
    var symbol: String = ""
)

fun CurrencyItem.displayLabel(): String = symbol.trim().ifEmpty { name }

data class DayGroup(
    var id: String,
    var name: String,
    var start: String,
    var end: String,
    var accountIds: MutableList<String> = mutableListOf()
)

data class WarehouseDay(
    var id: Long,
    var name: String,
    var date: String,
    var location: String,
    var groupId: String
)

data class StoreItem(
    var id: Long,
    var name: String,
    var barcode: String,
    var category: String,
    var unit: String,
    var cost: Double,
    var margin: Double,
    var price: Double,
    var min: Double,
    var stock: MutableMap<Long, Double> = mutableMapOf()
)

data class ItemGroup(
    var id: Long,
    var name: String,
    var unit: String
)

data class Folder(
    var id: String,
    var name: String
)

data class DayInvoice(
    var id: String = "",
    var date: String,
    var qty: Double,
    var buy: Double,
    var exp: Double
)

data class BranchTransfer(
    var oldPrice: Double = 0.0,
    var newPrice: Double = 0.0,
    var rentShip: Double = 0.0,
    var rentRada: Double = 0.0,
    var weeklySale: Double = 0.0
)

data class Account(
    var id: Long,
    var name: String,
    var phone: String = "",
    var balance: Double = 0.0,
    var folderId: String = "",
    var creditLimit: Double = 0.0,
    var messageMethod: String = "whatsapp",
    var messageTiming: String = "manual",
    var verifiedAt: String = "",
    var transactions: MutableList<AccountTxn> = mutableListOf(),
    var transfers: MutableMap<String, BranchTransfer> = mutableMapOf(),
    var dayInvoices: MutableList<DayInvoice> = mutableListOf(),
    var postedBranch: MutableMap<String, Boolean> = mutableMapOf()
)

data class AccountTxn(
    var id: String,
    var date: String,
    var type: String,
    var note: String,
    var debit: Double,
    var credit: Double,
    var balance: Double,
    var ref: String = "",
    var groupId: String = "",
    var field: String = "",
    var kind: String = "",
    var receipt: String? = null
)

data class Cashbox(
    var id: Long,
    var name: String,
    var opening: Double = 0.0,
    var scope: String = "main"
)

data class ExpenseAccount(
    var id: Long,
    var name: String,
    var fixed: String = ""
)

data class CashTransaction(
    var date: String,
    var type: String,
    var ref: String,
    var amount: Double,
    var boxId: Long,
    var currency: String,
    var units: Double? = null,
    var rate: Double? = null,
    var cost: Double? = null,
    var invoiceId: String? = null,
    var vid: String? = null,
    var receipt: String? = null
)

data class SaleInvoice(
    var id: String,
    var date: String,
    var key: String,
    var customerId: Long,
    var customer: String,
    var warehouse: Long,
    var subtotal: Double,
    var discount: Double,
    var total: Double,
    var paid: Double,
    var due: Double,
    var cost: Double,
    var profit: Double,
    var paidCurrency: String,
    var paidUnits: Double,
    var paidRate: Double,
    var status: String,
    var items: MutableList<SaleLine> = mutableListOf()
)

data class SaleLine(
    var itemId: Long,
    var name: String,
    var qty: Double,
    var price: Double,
    var cost: Double,
    var total: Double,
    var lotAllocations: MutableList<LotAllocation> = mutableListOf()
)

data class LotAllocation(
    var purchaseId: Long,
    var qty: Double
)

data class SalesReturn(
    var id: String,
    var date: String,
    var invoiceId: String,
    var customer: String,
    var total: Double,
    var cost: Double,
    var cashPart: Double,
    var method: String
)

data class PurchaseItem(
    var id: Long = 0L,
    var date: String = "",
    var ref: String = "",
    var itemId: Long = 0L,
    var wh: Long = 0L,
    var qty: Double = 0.0,
    var cost: Double = 0.0,
    var total: Double = 0.0,
    var supplierId: Long? = null,
    var boxId: Long? = null,
    var invoiceTotal: Double = 0.0,
    var paidAmount: Double = 0.0,
    var dueAmount: Double = 0.0,
    var expiryDate: String = "",
    var remainingQty: Double = 0.0
)

typealias PurchaseInvoice = PurchaseItem

data class PurchaseReturn(
    var id: Long,
    var date: String,
    var ref: String,
    var supplier: String,
    var total: Double,
    var debtPart: Double,
    var cashPart: Double,
    var items: MutableList<PurchaseReturnItem> = mutableListOf()
)

data class PurchaseReturnItem(
    var itemId: Long,
    var qty: Double,
    var cost: Double
)

data class StockTransfer(
    var date: String = "",
    var itemId: Long = 0L,
    var itemName: String = "",
    var fromWh: Long = 0L,
    var toWh: Long = 0L,
    var qty: Double = 0.0
)

typealias CashTransfer = StockTransfer

data class StockMovement(
    var date: String,
    var type: String,
    var itemId: Long,
    var wh: Long,
    var inQty: Double,
    var outQty: Double,
    var note: String
)

data class ExpiryLoss(
    var id: Long,
    var date: String,
    var itemId: Long,
    var itemName: String,
    var wh: Long,
    var qty: Double,
    var cost: Double,
    var amount: Double,
    var note: String
)

data class TrashEntry(
    var id: Long = 0L,
    var date: String = "",
    var kind: String = "",
    var title: String = ""
)

typealias TrashItem = TrashEntry

data class BackupEntry(
    var date: String,
    var sizeBytes: Long,
    var label: String
)

data class SupplierPayment(
    var id: Long,
    var date: String,
    var supplierId: Long,
    var amount: Double,
    var boxId: Long,
    var note: String
)

data class ExpenseInvoice(
    var id: String,
    var ref: String,
    var date: String,
    var dayId: Long,
    var total: Double,
    var lines: MutableList<ExpenseInvoiceLine> = mutableListOf()
)

data class ExpenseInvoiceLine(
    var accountId: Long,
    var category: String,
    var ownerId: Long,
    var ownerName: String,
    var note: String,
    var amount: Double
)

data class OperatingExpense(
    var id: Long,
    var date: String,
    var accountId: Long,
    var amount: Double,
    var boxId: Long,
    var beneficiary: String,
    var ref: String,
    var note: String,
    var category: String = ""
)

data class YafaceStore(
    var settings: StoreSettings = StoreSettings(),
    var currencies: MutableList<CurrencyItem> = mutableListOf(
        CurrencyItem("يمني قديم", 1.0),
        CurrencyItem("يمني جديد", 1.0)
    ),
    var measureUnits: MutableList<String> = defaultMeasureUnits(),
    var dayGroups: MutableList<DayGroup> = mutableListOf(),
    var warehouses: MutableList<WarehouseDay> = mutableListOf(),
    var items: MutableList<StoreItem> = mutableListOf(),
    var itemGroups: MutableList<ItemGroup> = mutableListOf(),
    var customerFolders: MutableList<Folder> = mutableListOf(),
    var supplierFolders: MutableList<Folder> = mutableListOf(),
    var expenseOwnerFolders: MutableList<Folder> = mutableListOf(),
    var rentOwnerFolders: MutableList<Folder> = mutableListOf(),
    var customers: MutableList<Account> = mutableListOf(),
    var suppliers: MutableList<Account> = mutableListOf(),
    var expenseOwners: MutableList<Account> = mutableListOf(),
    var rentOwners: MutableList<Account> = mutableListOf(),
    var supplierPayments: MutableList<SupplierPayment> = mutableListOf(),
    var cashboxes: MutableList<Cashbox> = mutableListOf(),
    var expenseAccounts: MutableList<ExpenseAccount> = mutableListOf(),
    var purchases: MutableList<PurchaseItem> = mutableListOf(),
    var purchaseReturns: MutableList<PurchaseReturn> = mutableListOf(),
    var sales: MutableList<SaleInvoice> = mutableListOf(),
    var salesReturns: MutableList<SalesReturn> = mutableListOf(),
    var cash: MutableList<CashTransaction> = mutableListOf(),
    var transfers: MutableList<StockTransfer> = mutableListOf(),
    var exchangeOps: MutableList<ExchangeOperation> = mutableListOf(),
    var expenseInvoices: MutableList<ExpenseInvoice> = mutableListOf(),
    var operatingExpenses: MutableList<OperatingExpense> = mutableListOf(),
    var trashItems: MutableList<TrashEntry> = mutableListOf(),
    var backupHistory: MutableList<BackupEntry> = mutableListOf(),
    var movements: MutableList<StockMovement> = mutableListOf(),
    var expiryLosses: MutableList<ExpiryLoss> = mutableListOf()
)

data class ExchangeOperation(
    var id: Long,
    var date: String,
    var fromCurrency: String,
    var toCurrency: String,
    var fromAmount: Double,
    var toAmount: Double,
    var rate: Double
)
