package com.example.ui

import com.example.data.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Exact HTML/CSS print templates cloned from the attached Yaface HTML app:
 * - yafacePrintShell (data.js line 1672)
 * - printAccountLedger (data.js lines 1673-1682)
 * - printTxnVoucher (data.js line 1413)
 * - printCashboxDetailNow (data.js lines 1701-1727)
 * - printing-day / #dayDetailModal (ui.js lines 179-193)
 * - printWarehouseItems (data.js lines 725-730)
 */
object PrintHtmlTemplates {

    fun escapeHtml(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (c in raw) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun fmtQty(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.####", symbols)
        return df.format(value)
    }

    fun fmtMoney(store: YafaceStore, value: Double): String {
        val cur = store.settings.currency.ifBlank { "ريال يمني" }
        return StoreRepository.fmtAmount(value, cur)
    }

    fun fmtMoneyWithCur(value: Double, currencyName: String, rate: Double): String {
        val r = if (rate > 0.0) rate else 1.0
        return StoreRepository.fmtAmount(value / r, currencyName)
    }

    fun dateValSlash(iso: String): String {
        val clean = iso.trim()
        val m = Regex("""(\d{4})-(\d{2})-(\d{2})""").find(clean)
        if (m != null) return "${m.groupValues[3]}/${m.groupValues[2]}/${m.groupValues[1]}"
        return if (clean.isBlank()) "—" else clean
    }

    fun cbvDateKey(raw: String): String {
        val cleaned = raw
            .replace("\u200e", "")
            .replace("\u200f", "")
            .map { ch ->
                val idx = "٠١٢٣٤٥٦٧٨٩".indexOf(ch)
                if (idx >= 0) ('0' + idx) else ch
            }
            .joinToString("")
        Regex("""(\d{4})-(\d{2})-(\d{2})""").find(cleaned)?.let {
            return it.groupValues[1] + it.groupValues[2] + it.groupValues[3]
        }
        Regex("""(\d{1,2})/(\d{1,2})/(\d{4})""").find(cleaned)?.let {
            return it.groupValues[3] + it.groupValues[2].padStart(2, '0') + it.groupValues[1].padStart(2, '0')
        }
        return ""
    }

    fun cbvKindKey(type: String): String {
        val y = type.trim()
        return when {
            y.contains("فارق صرف") -> "fx"
            y.contains("صرف عملة") || y.contains("شراء عملة") || y.contains("بيع عملة") || y.contains("استلام بيع عملة") -> "ex"
            y.contains("تحويل بين الصرافين") -> "xf"
            y.contains("ترحيل") -> "tr"
            y.contains("عمولة") -> "hw"
            y.startsWith("حوالة") -> "hw"
            y == "صرف" -> "pay"
            else -> "other"
        }
    }

    private fun currentStamp(settings: StoreSettings): String {
        val now = Date()
        val d = settings.docDesign
        val showDate = settings.printDate && d.showPrintDate
        val showTime = settings.printTime && d.showPrintTime
        val stamp = when {
            showDate && showTime -> SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar", "YE")).format(now)
            showDate -> SimpleDateFormat("yyyy/MM/dd", Locale("ar", "YE")).format(now)
            showTime -> SimpleDateFormat("hh:mm a", Locale("ar", "YE")).format(now)
            else -> ""
        }
        return stamp.toEnglishDigits()
    }

    private fun resolveColor(value: String, fallback: String): String =
        if (value.isBlank() || value == "auto") fallback else value.trim()

    /**
     * Exact HTML shell applying DocumentDesignSettings to every printed document in the app.
     */
    fun yafacePrintShell(
        title: String,
        body: String,
        settings: StoreSettings,
        extraCss: String = "",
        docType: String = "ledger"
    ): String {
        val d = settings.docDesign
        val ov = d.customByDoc[docType]?.takeIf { it.enabled }
        val tableBorders = ov?.tableBorders ?: d.tableBorders
        val borderColorMode = ov?.borderColorMode ?: d.borderColorMode
        val cellShape = ov?.cellShape ?: d.cellShape
        val hfStyle = ov?.headerFooterStyle ?: d.headerFooterStyle
        val altShade = (ov?.altRowShade ?: d.altRowShade).coerceIn(0.0, 40.0) / 100.0
        val cellDensity = ov?.cellDensity ?: d.cellDensity

        val paper = settings.printPaper.ifBlank { "A4" }
        val land = paper == "A4" && settings.printOrientation == "landscape"
        val basePx = when (settings.printFont) {
            "small" -> 10.0
            "large" -> 14.0
            else -> 12.0
        }
        val fsPx = (basePx + d.bodyFontSizeDelta * 0.6).coerceIn(8.5, 20.0)
        val bodyLh = d.bodyLineHeight.coerceIn(0.95, 2.2)
        val headerLh = d.headerLineHeight.coerceIn(0.95, 2.2)

        val generalColor = resolveColor(d.generalTextColor, settings.printColor.ifBlank { "#111111" })
        val blueColor = resolveColor(d.blueTextColor, "#0D47A1")
        val redColor = resolveColor(d.redTextColor, "#C62828")
        val hdrInfoColor = resolveColor(d.headerTextColorMode, "#374151")
        val thTextColor = resolveColor(ov?.headerTextColor ?: d.headerTextColor, if (hfStyle == "filled") "#ffffff" else generalColor)
        val tfTextColor = resolveColor(ov?.footerTextColor ?: d.footerTextColor, generalColor)
        val borderColor = when (borderColorMode) {
            "gray" -> "#9e9e9e"
            "current" -> "#536174"
            else -> blueColor
        }
        val thBg = when (hfStyle) {
            "light" -> "rgba(13,71,161,0.12)"
            "colored_line" -> "#ffffff"
            else -> blueColor
        }
        val cellPad = when (cellDensity) {
            "compact" -> "3px 4px"
            "spacious" -> "10px 8px"
            else -> "6px 5px"
        }
        val cellRadius = if (cellShape == "soft" || cellShape == "separated_rounded") "6px" else "0"
        val tblBorderCss = when (tableBorders) {
            "horizontal" -> "border-left:none;border-right:none;border-top:1px solid $borderColor;border-bottom:1px solid $borderColor;"
            "vertical" -> "border-top:none;border-bottom:none;border-left:1px solid $borderColor;border-right:1px solid $borderColor;"
            "light" -> "border:0.5px solid #cbd5e1;"
            else -> "border:1px solid $borderColor;"
        }

        val pageSize = when (paper) {
            "80mm" -> "80mm auto"
            "58mm" -> "58mm auto"
            else -> "$paper ${if (land) "landscape" else "portrait"}"
        }
        val pageMargin = if (paper == "A4" || paper == "A5") "${d.pageMarginMm.coerceIn(2.0, 24.0)}mm" else "4mm"
        val bodyPad = if (paper == "A4" || paper == "A5") "8px" else "4px"

        val nameAr = escapeHtml(d.nameAr.ifBlank { settings.store })
        val addressAr = escapeHtml(d.addressAr.ifBlank { settings.address })
        val contactsRaw = d.contactsText.ifBlank { settings.phone }
        val contactsHtml = escapeHtml(contactsRaw).replace("\n", "<br>")
        val nameEn = escapeHtml(d.nameEn)
        val addressEn = escapeHtml(d.addressEn)
        val owner = escapeHtml(settings.owner)
        val stamp = escapeHtml(currentStamp(settings))

        val logoHeightPx = (60.0 + d.logoPrintSize * 2.0).coerceIn(36.0, 140.0).toInt()
        val bannerHeightPx = (60.0 + d.logoPrintSize * 3.0).coerceIn(50.0, 200.0).toInt()
        val hasLogo = d.logoBase64.startsWith("data:image/")
        val logoTag = if (hasLogo) """<img src="${d.logoBase64}" style="max-height:${logoHeightPx}px;max-width:120px;object-fit:contain" alt="logo">""" else ""

        val nameSizePx = (17.0 + d.companyNameSizeDelta * 0.8 + d.headerFontSizeDelta * 0.6).coerceIn(11.0, 28.0)
        val infoSizePx = (11.0 + d.infoLineSizeDelta * 0.5 + d.headerFontSizeDelta * 0.4).coerceIn(8.0, 16.0)
        val dividerCss = if (d.showHeaderDivider) {
            if (d.headerStyle == "double_line") "border-bottom:3px double $blueColor;" else "border-bottom:2px solid $blueColor;"
        } else "border-bottom:none;"
        val headerBgCss = when (d.headerStyle) {
            "colored_bar" -> "background:rgba(13,71,161,0.08);padding:8px 10px;"
            "framed" -> "border:1.5px solid $blueColor;border-radius:8px;padding:8px 10px;"
            else -> "padding:0 4px 8px;"
        }
        val taxHtml = if (d.showTaxNumber && d.taxNumber.isNotBlank()) """<div class="meta">الرقم الضريبي: ${escapeHtml(d.taxNumber)}</div>""" else ""
        val enColHtml = if (d.showEnglishInfo && (nameEn.isNotBlank() || addressEn.isNotBlank())) {
            """<div style="text-align:left;direction:ltr"><div class="name">$nameEn</div><div class="meta">$addressEn</div><div class="meta">$contactsHtml</div></div>"""
        } else """<div style="text-align:left" class="meta">$contactsHtml</div>"""

        val headerHtml = when {
            !settings.printStoreHeader -> ""
            d.useFullHeaderImage && hasLogo ->
                """<div style="text-align:center;margin:${d.headerSpaceBefore}px 0 ${d.headerSpaceAfter + 8}px;$dividerCss"><img src="${d.logoBase64}" style="width:100%;max-height:${bannerHeightPx}px;object-fit:contain" alt="header"></div>"""
            !d.showHeaderInfo -> ""
            d.headerStyle == "centered" ->
                """<div class="company-header" style="display:block;text-align:center;margin-top:${d.headerSpaceBefore}px;margin-bottom:${d.headerSpaceAfter + 9}px;$headerBgCss $dividerCss">$logoTag<div class="name">$nameAr</div>${if (addressAr.isNotBlank()) """<div class="meta">$addressAr</div>""" else ""}${if (contactsHtml.isNotBlank()) """<div class="meta">$contactsHtml</div>""" else ""}$taxHtml</div>"""
            else ->
                """<div class="company-header" style="grid-template-columns:${if (hasLogo) "1.2fr auto 1.2fr" else "1fr 1fr"};margin-top:${d.headerSpaceBefore}px;margin-bottom:${d.headerSpaceAfter + 9}px;row-gap:${d.headerRowGap}px;$headerBgCss $dividerCss"><div><div class="name">$nameAr</div>${if (addressAr.isNotBlank()) """<div class="meta">$addressAr</div>""" else ""}${if (owner.isNotBlank() && addressAr.isBlank()) """<div class="meta">$owner</div>""" else ""}${if (contactsHtml.isNotBlank()) """<div class="meta">$contactsHtml</div>""" else ""}$taxHtml</div>${if (hasLogo) """<div style="display:flex;align-items:center;justify-content:center;padding:0 6px">$logoTag</div>""" else ""}$enColHtml</div>"""
        }

        val titleCss = when (d.titleBoxStyle) {
            "classic_box" -> "background:#fff;color:$generalColor;border:1.5px solid $blueColor;border-radius:2px;"
            "colored" -> "background:${blueColor}22;color:$blueColor;border:1.5px solid $blueColor;border-radius:4px;"
            "colored_rounded" -> "background:${blueColor}22;color:$blueColor;border:1.5px solid $blueColor;border-radius:16px;"
            "rounded_border" -> "background:#fff;color:$generalColor;border:1.5px solid $blueColor;border-radius:16px;"
            "bottom_line" -> "background:#fff;color:$blueColor;border:none;border-bottom:2.5px solid $blueColor;border-radius:0;"
            else -> "background:${blueColor}26;color:$generalColor;border:1.5px solid $blueColor;border-radius:4px;"
        }
        val titleWidth = d.titleBoxWidth.coerceIn(120.0, 360.0).toInt()
        val metaHtml = if (stamp.isNotBlank()) """<div class="meta-line">$stamp</div>""" else ""

        // Signatures, Stamp & Notes
        val docNote = d.docNotes[docType].orEmpty().trim()
        val noteHtml = if (docNote.isNotBlank()) """<div style="margin-top:8px;padding:6px 8px;border-top:1px dashed $borderColor;font-size:${(fsPx - 1).coerceAtLeast(8.0)}px;color:$generalColor">${escapeHtml(docNote)}</div>""" else ""

        val showSignStamp = when (docType) {
            "invoice" -> d.showSignStampOnInvoices
            "quote" -> d.showSignStampOnQuotes != "none"
            else -> true
        }
        val signLabels = if (docType == "invoice" || docType == "quote" || docType == "warehouse") {
            listOf(d.invSignLabel1, d.invSignLabel2, d.invSignLabel3, d.invSignLabel4)
        } else {
            listOf(d.signLabel1, d.signLabel2, d.signLabel3, d.signLabel4)
        }
        val labelsRowHtml = if (showSignStamp) {
            """<div style="display:flex;justify-content:space-between;gap:10px;margin-top:${(d.signNamesGap).coerceAtLeast(10.0)}px;font-weight:700;font-size:${(fsPx - 1).coerceAtLeast(9.0)}px;color:$generalColor">${signLabels.joinToString("") { """<span style="flex:1;text-align:center">${escapeHtml(it)}</span>""" }}</div>"""
        } else ""

        val signH = (48.0 + d.signaturePrintSize * 1.4).coerceIn(28.0, 120.0).toInt()
        val stampH = (56.0 + d.stampPrintSize * 1.4).coerceIn(32.0, 130.0).toInt()
        val hasSign = d.signatureBase64.startsWith("data:image/") && (docType != "quote" || d.showSignStampOnQuotes == "sign" || d.showSignStampOnQuotes == "both")
        val hasStamp = d.stampBase64.startsWith("data:image/") && (docType != "quote" || d.showSignStampOnQuotes == "stamp" || d.showSignStampOnQuotes == "both")
        val justifySign = when (d.signStampPosition) {
            "right" -> "flex-start"
            "left" -> "flex-end"
            "center" -> "center"
            else -> "space-between"
        }
        val signStampHtml = if (showSignStamp && (hasSign || hasStamp)) {
            """<div style="display:flex;justify-content:$justifySign;align-items:center;gap:16px;padding:0 ${d.signStampSideMargin}px;margin-top:${d.signStampSpaceTop + 6}px;margin-bottom:${d.signStampSpaceBottom}px">${if (hasSign) """<div style="text-align:center"><img src="${d.signatureBase64}" style="max-height:${signH}px;object-fit:contain" alt="sign">${if (d.showTextUnderSign) """<div style="font-size:9px;color:$hdrInfoColor">التوقيع</div>""" else ""}</div>""" else ""}${if (hasStamp) """<div style="text-align:center"><img src="${d.stampBase64}" style="max-height:${stampH}px;object-fit:contain" alt="stamp">${if (d.showTextUnderStamp) """<div style="font-size:9px;color:$hdrInfoColor">الختم</div>""" else ""}</div>""" else ""}</div>"""
        } else ""

        val footerHtml = if (d.showFooter) {
            val fText = escapeHtml(d.footerText.ifBlank { "الإداري الشامل برو" })
            val rightSpan = if (stamp.isNotBlank()) "<span>$stamp</span>" else if (d.showPageNumbers) "<span>1 / 1</span>" else "<span></span>"
            """<div class="print-footer" style="font-size:${d.footerFontSize.coerceIn(8.0, 14.0)}px"><span>$fText</span>$rightSpan</div>"""
        } else ""

        val frameCss = if (d.frameEnabled) {
            val fStyle = when (d.frameStyle) {
                "double" -> "double"
                "dashed" -> "dashed"
                else -> "solid"
            }
            val fRadius = if (d.frameStyle == "rounded") "12px" else "0"
            val fColor = resolveColor(d.frameColorHex, blueColor)
            "border:${d.frameThickness.coerceIn(0.8, 5.0)}px $fStyle $fColor;border-radius:$fRadius;padding:10px;"
        } else ""

        val wmAlpha = (d.watermarkOpacity / 100.0).coerceIn(0.02, 0.35)
        val watermarkHtml = if (d.watermarkEnabled) {
            if (d.watermarkUseLogo && hasLogo) {
                """<div class="wm"><img src="${d.logoBase64}" style="max-width:240px;opacity:$wmAlpha" alt=""></div>"""
            } else {
                """<div class="wm" style="opacity:$wmAlpha;color:$blueColor">${escapeHtml(d.watermarkText.ifBlank { d.nameAr.ifBlank { settings.store } })}</div>"""
            }
        } else ""

        val fontFam = "'${escapeHtml(d.bodyFont)}',Tahoma,Arial,sans-serif"
        val hdrFontFam = "'${escapeHtml(d.headerFont)}',Tahoma,Arial,sans-serif"
        val altBg = "rgba(13,71,161,$altShade)"

        return """<!doctype html><html dir="rtl" lang="ar"><head><meta charset="utf-8"><title>${escapeHtml(title)}</title><style>
@page{size:$pageSize;margin:$pageMargin}
*{box-sizing:border-box}
body{font-family:$fontFam;background:#fff;color:$generalColor;font-size:${fsPx}px;line-height:$bodyLh;margin:0;padding:$bodyPad;direction:rtl;-webkit-print-color-adjust:exact;print-color-adjust:exact}
.page-wrap{position:relative;$frameCss}
.wm{position:fixed;top:40%;left:50%;transform:translate(-50%,-50%) rotate(-24deg);font-size:42px;font-weight:900;pointer-events:none;z-index:0;white-space:nowrap}
.content-wrap{position:relative;z-index:1}
.company-header{display:grid;gap:8px;font-family:$hdrFontFam;line-height:$headerLh}
.company-header .name{font-size:${nameSizePx}px;font-weight:900;color:$blueColor}
.company-header .meta{font-size:${infoSizePx}px;color:$hdrInfoColor}
.doc-title{min-width:${titleWidth}px;width:max-content;max-width:100%;margin:7px auto 10px;padding:6px 26px;font-size:18px;font-weight:900;text-align:center;$titleCss}
.meta-line{text-align:center;font-size:11px;color:$hdrInfoColor;margin:4px 0 8px}
.print-table{width:100%;border-collapse:${if (cellShape.startsWith("separated")) "separate" else "collapse"};border-spacing:${if (cellShape.startsWith("separated")) "${d.cellGap}px" else "0"};table-layout:fixed;margin:8px 0}
.print-table th,.print-table td{$tblBorderCss padding:$cellPad;text-align:center;vertical-align:middle;overflow-wrap:anywhere;border-radius:$cellRadius}
.print-table th{background:$thBg;color:$thTextColor;font-weight:900;${if (hfStyle == "colored_line") "border-bottom:2px solid $blueColor;" else ""}}
.print-table tbody tr:nth-child(even) td{background:$altBg}
.print-table tfoot th,.print-table tfoot td{color:$tfTextColor}
.print-table tr{page-break-inside:avoid}
.summary{display:flex;justify-content:space-between;gap:10px;border:1px solid $borderColor;padding:8px;margin-top:9px;font-weight:900;color:$blueColor}
.print-footer{display:flex;justify-content:space-between;border-top:1px solid #777;margin-top:18px;padding-top:7px;color:#555}
.account-print-table .out,.amt-red{color:$redColor!important}
@media print{button,.actions{display:none!important}}
$extraCss
</style></head><body><div class="page-wrap">$watermarkHtml<div class="content-wrap">$headerHtml<div class="doc-title">${escapeHtml(title)}</div>$metaHtml$body$noteHtml$signStampHtml$labelsRowHtml$footerHtml</div></div></body></html>"""
    }

    /**
     * Generates a realistic HTML document preview for the Document Designer's "فتح PDF" action.
     */
    fun buildDesignerSampleHtml(
        store: YafaceStore,
        docType: String,
        title: String
    ): String {
        val d = store.settings.docDesign
        val cur = StoreRepository.currencyLabel(store.settings.currency, store.currencies)
        val body = when (docType) {
            "voucher", "notice", "remit" -> """
<table class="print-table">
<tbody>
<tr><th style="width:28%">المبلغ</th><td class="amt-red" style="font-weight:900;font-size:15px">1,000,000 ${escapeHtml(cur)}</td><th style="width:22%">رقم السند</th><td class="amt-red" style="font-weight:900">3749</td></tr>
<tr><th>الحساب</th><td colspan="3" style="text-align:right;font-weight:700">الأخ / حساب تجريبي المحترم</td></tr>
<tr><th>${escapeHtml(d.receiptFirstLine.ifBlank { "لكم مبلغ /" })}</th><td colspan="3" style="text-align:right">مليون ${escapeHtml(cur)} فقط لا غير</td></tr>
<tr><th>وذلك مقابل</th><td colspan="3" style="text-align:right">تحويل رصيد ومعاينة قالب الطباعة</td></tr>
${if (d.showRemainingBalance) """<tr><th>الرصيد المتبقي</th><td colspan="3" style="font-weight:800">${escapeHtml(d.creditWord)}: 250,000 ${escapeHtml(cur)}</td></tr>""" else ""}
</tbody>
</table>
""".trimIndent()
            "warehouse" -> """
<table class="print-table">
<thead><tr><th>الصنف</th><th>الوحدة</th><th>الكمية</th></tr></thead>
<tbody>
<tr><td>صنف تجريبي 1</td><td>كرتون</td><td>5</td></tr>
<tr><td>صنف تجريبي 2</td><td>حبة</td><td>12</td></tr>
</tbody>
</table>
""".trimIndent()
            "ledger" -> """
<table class="print-table">
<thead><tr><th>التاريخ</th><th>البيان</th><th>${escapeHtml(d.creditWord)}</th><th>${escapeHtml(d.debitWord)}</th><th>الرصيد</th></tr></thead>
<tbody>
<tr><td>${escapeHtml(todayIso())}</td><td style="text-align:right">مبيعات نقدية</td><td>15,000</td><td>—</td><td>15,000</td></tr>
<tr><td>${escapeHtml(todayIso())}</td><td style="text-align:right">سند قبض</td><td>—</td><td class="amt-red">5,000</td><td>10,000</td></tr>
</tbody>
</table>
""".trimIndent()
            else -> """
<table class="print-table">
<thead><tr><th>الصنف</th><th>الكمية</th><th>السعر</th><th>الإجمالي</th></tr></thead>
<tbody>
<tr><td>صنف تجريبي 1</td><td>5</td><td>4,500</td><td class="amt-red">22,500</td></tr>
<tr><td>صنف تجريبي 2</td><td>12</td><td>1,250</td><td class="amt-red">15,000</td></tr>
</tbody>
<tfoot><tr><th colspan="3">الإجمالي</th><th class="amt-red">37,500 ${escapeHtml(cur)}</th></tr></tfoot>
</table>
""".trimIndent()
        }
        return yafacePrintShell(title, body, store.settings, docType = docType)
    }

    /**
     * Exact clone of printAccountLedger (data.js lines 1673-1682).
     */
    fun buildAccountLedgerHtml(
        store: YafaceStore,
        account: Account,
        transactions: List<AccountTxn> = account.transactions,
        currencyName: String = store.settings.currency.ifBlank { "العملة المحلية" },
        currencyRate: Double = 1.0,
        title: String = "كشف حساب"
    ): String {
        val showNote = store.settings.printAccountNote
        val r = if (currencyRate > 0.0) currencyRate else 1.0
        val moneyCur: (Double) -> String = { v -> StoreRepository.fmtAmount(v / r, currencyName) }
        val debit = transactions.sumOf { it.debit }
        val credit = transactions.sumOf { it.credit }
        val bal = account.balance
        val remainingOut = if (bal < 0.0) abs(bal) else 0.0
        val remainingIn = if (bal > 0.0) bal else 0.0

        val rowsHtml = if (transactions.isEmpty()) {
            """<tr><td colspan="5" class="empty">لا توجد حركات</td></tr>"""
        } else {
            transactions.joinToString("") { t ->
                val mainStmt = if (showNote) t.note.ifBlank { t.ref.ifBlank { t.type.ifBlank { "—" } } } else t.type.ifBlank { "—" }
                val subType = if (showNote && t.type.isNotBlank() && t.note.isNotBlank()) "<small>${escapeHtml(t.type)}</small>" else ""
                val dStr = if (t.debit != 0.0) moneyCur(t.debit) else ""
                val cStr = if (t.credit != 0.0) moneyCur(t.credit) else ""
                val bClass = if (t.balance >= 0.0) "in" else "out"
                """<tr><td>${escapeHtml(t.date)}</td><td class="statement">${escapeHtml(mainStmt)}$subType</td><td class="in">$dStr</td><td class="out">$cStr</td><td class="balance $bClass">${moneyCur(t.balance)}</td></tr>"""
            }
        }

        val phonePart = if (account.phone.isNotBlank()) " — ${escapeHtml(account.phone)}" else ""
        val verifiedPart = if (title == "مصادقة حساب") {
            """<div class="meta-line" style="margin-top:8px;font-weight:700;color:#178148">✓ تم استخراج مصادقة الحساب وتطابق الرصيد بتاريخ ${escapeHtml(dateValSlash(todayIso()))}</div>"""
        } else ""

        val creditLbl = escapeHtml(store.settings.docDesign.creditWord.ifBlank { "لكم" })
        val debitLbl = escapeHtml(store.settings.docDesign.debitWord.ifBlank { "عليكم" })
        val body = """
<div class="account-print-name">${escapeHtml(account.name)}$phonePart</div>
<table class="print-table account-print-table">
<thead><tr><th>التاريخ</th><th>البيان</th><th class="in">$creditLbl</th><th class="out">$debitLbl</th><th>الرصيد</th></tr></thead>
<tbody>$rowsHtml</tbody>
<tfoot>
<tr class="account-total"><th colspan="2">الإجمالي</th><th>${moneyCur(debit)}</th><th>${moneyCur(credit)}</th><th>${moneyCur(bal)}</th></tr>
<tr class="account-remaining"><th colspan="2">الباقي</th><th>${moneyCur(remainingIn)}</th><th>${moneyCur(remainingOut)}</th><th>${moneyCur(bal)}</th></tr>
</tfoot>
</table>
<div class="account-balance-box">الرصيد ${if (bal >= 0.0) creditLbl else debitLbl}: ${moneyCur(abs(bal))} (${escapeHtml(StoreRepository.currencyLabel(currencyName, store.currencies))})</div>
$verifiedPart
""".trimIndent()

        val css = """
.account-print-name{text-align:center;font-size:18px;font-weight:900;margin:12px auto 7px;padding-bottom:8px;border-bottom:2px dotted #9aa6b8;width:min(100%,650px)}
.account-print-table th,.account-print-table td{padding:7px 6px}
.account-print-table th:nth-child(1){width:16%}
.account-print-table th:nth-child(2){width:38%}
.account-print-table th:nth-child(3),.account-print-table th:nth-child(4){width:15%}
.account-print-table th:nth-child(5){width:16%}
.account-print-table .statement{text-align:right;white-space:pre-line}
.account-print-table .statement small{display:block;color:#6b7280;font-size:9px;margin-top:2px}
.account-print-table .in{color:#16804a;font-weight:800}
.account-print-table .out{color:#cf3434;font-weight:800}
.account-print-table .balance{font-weight:800}
.account-print-table tfoot th{background:#f1f3f6;color:#111}
.account-balance-box{margin-top:6px;padding:10px;border:1px solid #8996a8;border-radius:10px;text-align:center;font-size:16px;font-weight:900;box-shadow:0 2px 5px rgba(0,0,0,.07)}
.account-print-table tr{page-break-inside:avoid}
""".trimIndent()

        return yafacePrintShell(title, body, store.settings, css)
    }

    /**
     * Exact clone of printTxnVoucher (data.js line 1413).
     */
    fun buildTxnVoucherHtml(
        store: YafaceStore,
        accountName: String,
        typeLabel: String,
        amountText: String,
        noteText: String,
        dateText: String,
        balanceAfterText: String
    ): String {
        val body = """
<div class="account-print-name">${escapeHtml(accountName)}</div>
<table class="print-table voucher-table">
<tbody>
<tr><td class="lbl">النوع</td><td>${escapeHtml(typeLabel)}</td></tr>
<tr><td class="lbl">المبلغ</td><td><strong>${escapeHtml(amountText)}</strong></td></tr>
<tr><td class="lbl">البيان</td><td>${escapeHtml(noteText.ifBlank { "—" })}</td></tr>
<tr><td class="lbl">التاريخ</td><td>${escapeHtml(dateText.ifBlank { "—" })}</td></tr>
<tr><td class="lbl">الرصيد بعد المعاملة</td><td><strong>${escapeHtml(balanceAfterText)}</strong></td></tr>
</tbody>
</table>
""".trimIndent()
        val css = """
.account-print-name{text-align:center;font-size:17px;font-weight:900;margin:10px auto 12px;padding-bottom:6px;border-bottom:2px dotted #9aa6b8}
.voucher-table td{padding:10px;text-align:right;font-size:13px;border:1px solid #536174}
.voucher-table td.lbl{width:34%;background:#f1f3f6;font-weight:800}
""".trimIndent()
        return yafacePrintShell("سند معاملة — $accountName", body, store.settings, css, docType = "voucher")
    }

    /**
     * Exact clone of printCashboxDetailNow (data.js lines 1701-1727):
     * One page per selected currency with 9-column merged-header table + .cr-summary,
     * followed by a final .currency-summary-report page.
     */
    fun buildCashboxCurrenciesHtml(
        store: YafaceStore,
        box: Cashbox,
        fromDate: String,
        toDate: String,
        selectedCurrencies: List<String>
    ): String {
        val base = StoreRepository.boxBase(store, box.id)
        data class IndexedTxn(val idx: Int, val txn: CashTransaction, val dateKey: String)

        val all = store.cash
            .mapIndexedNotNull { i, t ->
                if (t.boxId == box.id) IndexedTxn(i, t, cbvDateKey(t.date)) else null
            }
            .sortedWith(compareBy<IndexedTxn> { it.dateKey }.thenBy { it.idx })

        val groupIndex = mutableMapOf<String, Int>()
        val groups = mutableListOf<MutableList<CashTransaction>>()
        all.forEach { entry ->
            val t = entry.txn
            val kd = cbvKindKey(t.type)
            val key = when {
                !t.vid.isNullOrBlank() -> "v:${t.vid}"
                kd == "ex" -> "x|${t.date}|${t.ref}"
                else -> "k|${t.invoiceId.orEmpty()}|${t.date}|${t.type}|${t.ref}"
            }
            val existing = groupIndex[key]
            if (existing != null) {
                groups[existing].add(t)
            } else {
                groupIndex[key] = groups.size
                groups.add(mutableListOf(t))
            }
        }

        val fromKey = fromDate.replace("-", "")
        val toKey = toDate.replace("-", "")
        val invRegex = Regex("""INV-\d+""")

        data class CurrencySummary(
            val cur: String,
            val totalIn: Double,
            val totalOut: Double,
            val totalValueIn: Double,
            val totalValueOut: Double,
            val balance: Double
        )

        val currencyTotals = mutableListOf<CurrencySummary>()
        val sectionsHtml = selectedCurrencies.joinToString("") { cur ->
            var running = if (cur == base) box.opening else 0.0
            var totalIn = 0.0
            var totalOut = 0.0
            var totalValueIn = 0.0
            var totalValueOut = 0.0

            data class TimelineRow(
                val matching: List<CashTransaction>,
                val units: Double,
                val value: Double,
                val dateKey: String,
                var balance: Double = 0.0
            )

            val timeline = groups.mapNotNull { gRows ->
                val matching = gRows.filter { (it.currency.ifBlank { base }) == cur }
                if (matching.isEmpty()) null
                else {
                    val units = matching.sumOf { it.units ?: it.amount }
                    val value = matching.sumOf { it.amount }
                    TimelineRow(matching, units, value, cbvDateKey(gRows.firstOrNull()?.date.orEmpty()))
                }
            }
            timeline.forEach { row ->
                running += row.units
                row.balance = running
            }
            val chosen = timeline.filter {
                (fromKey.isBlank() || it.dateKey >= fromKey) && (toKey.isBlank() || it.dateKey <= toKey)
            }
            chosen.forEach { x ->
                if (x.units >= 0.0) {
                    totalIn += x.units
                    totalValueIn += abs(x.value)
                } else {
                    totalOut += abs(x.units)
                    totalValueOut += abs(x.value)
                }
            }

            val rowsHtml = if (chosen.isEmpty()) {
                """<tr><td colspan="9">لا توجد حركات لهذه العملة خلال الفترة المحددة</td></tr>"""
            } else {
                chosen.asReversed().joinToString("") { x ->
                    val t = x.matching.first()
                    val dir = when {
                        x.units > 0.0 -> "لكم"
                        x.units < 0.0 -> "عليكم"
                        else -> "—"
                    }
                    val rate = t.rate ?: 1.0
                    val currencyIn = if (x.units > 0.0) fmtQty(x.units) else ""
                    val currencyOut = if (x.units < 0.0) fmtQty(abs(x.units)) else ""
                    val valueIn = if (x.units > 0.0) fmtQty(abs(x.value)) else ""
                    val valueOut = if (x.units < 0.0) fmtQty(abs(x.value)) else ""
                    val ref = t.ref.trim()
                    val invoice = t.invoiceId?.takeIf { it.isNotBlank() } ?: invRegex.find(ref)?.value
                    val detail = listOfNotNull(
                        t.type.takeIf { it.isNotBlank() },
                        invoice?.takeIf { it.isNotBlank() },
                        ref.takeIf { it.isNotBlank() }
                    ).joinToString(" — ").ifBlank { "—" }

                    """<tr><td>${escapeHtml(t.date.ifBlank { "—" })}</td><td>${escapeHtml(t.type.ifBlank { dir })}</td><td class="in">$currencyIn</td><td class="out">$currencyOut</td><td>${fmtQty(rate)}</td><td class="in">$valueIn</td><td class="out">$valueOut</td><td class="balance">${fmtQty(x.balance)} ${escapeHtml(cur)}</td><td class="statement">${escapeHtml(detail)}</td></tr>"""
                }
            }

            val balance = StoreRepository.boxCurrencyBalance(store, box.id, cur)
            currencyTotals.add(CurrencySummary(cur, totalIn, totalOut, totalValueIn, totalValueOut, balance))
            val curLbl = StoreRepository.currencyLabel(cur, store.currencies)
            val baseLbl = StoreRepository.currencyLabel(base, store.currencies)

            val summary = """<div class="cr-summary"><span>الإجمالي لكم: ${fmtQty(totalIn)} ${escapeHtml(curLbl)}　 |　 بعد الصرف: ${fmtQty(totalValueIn)} ${escapeHtml(baseLbl)}</span><span>الإجمالي عليكم: ${fmtQty(totalOut)} ${escapeHtml(curLbl)}　 |　 بعد الصرف: ${fmtQty(totalValueOut)} ${escapeHtml(baseLbl)}</span><b>صافي/رصيد العملة: ${fmtQty(balance)} ${escapeHtml(curLbl)}</b></div>"""

            """<section class="currency-report"><h2>كشف العملة: ${escapeHtml(curLbl)}</h2><div class="cr-meta">الصندوق: ${escapeHtml(box.name)}　|　 الفترة: من ${dateValSlash(fromDate)} إلى ${dateValSlash(toDate)}</div><table class="print-table currency-table"><thead><tr><th rowspan="2">التاريخ</th><th rowspan="2">نوع السند</th><th colspan="2">مبلغ العملة</th><th rowspan="2">سعر الصرف</th><th colspan="2">القيمة بعد الصرف (${escapeHtml(baseLbl)})</th><th rowspan="2">الرصيد (${escapeHtml(curLbl)})</th><th rowspan="2">البيان</th></tr><tr><th class="in">لكم</th><th class="out">عليكم</th><th class="in">لكم</th><th class="out">عليكم</th></tr></thead><tbody>$rowsHtml</tbody></table>$summary</section>"""
        }

        val baseLblSummary = StoreRepository.currencyLabel(base, store.currencies)
        val summaryRowsHtml = if (currencyTotals.isEmpty()) {
            """<tr><td colspan="6">لا توجد بيانات</td></tr>"""
        } else {
            currencyTotals.joinToString("") { x ->
                val xLbl = StoreRepository.currencyLabel(x.cur, store.currencies)
                """<tr><td>${escapeHtml(xLbl)}</td><td class="in">${fmtQty(x.totalIn)}</td><td class="out">${fmtQty(x.totalOut)}</td><td>${fmtQty(x.totalValueIn)} ${escapeHtml(baseLblSummary)}</td><td>${fmtQty(x.totalValueOut)} ${escapeHtml(baseLblSummary)}</td><td class="balance">${fmtQty(x.balance)} ${escapeHtml(xLbl)}</td></tr>"""
            }
        }

        val summaryPage = """<section class="currency-summary-report"><h2>الملخص التجميعي للعملات</h2><div class="cr-meta">الصندوق: ${escapeHtml(box.name)}　|　 الفترة: من ${dateValSlash(fromDate)} إلى ${dateValSlash(toDate)}</div><table class="print-table currency-summary-table"><thead><tr><th>العملة</th><th>إجمالي لكم</th><th>إجمالي عليكم</th><th>القيمة بعد الصرف — لكم (${escapeHtml(baseLblSummary)})</th><th>القيمة بعد الصرف — عليكم (${escapeHtml(baseLblSummary)})</th><th>الرصيد النهائي</th></tr></thead><tbody>$summaryRowsHtml</tbody></table></section>"""

        val body = (sectionsHtml.ifBlank { """<div class="meta-line">لم يتم تحديد عملة للطباعة</div>""" }) + summaryPage

        val css = """
.currency-report{page-break-after:always;break-after:page}
.currency-report:last-child{page-break-after:auto;break-after:auto}
.currency-report h2{text-align:center;font-size:18px;margin:12px 0 5px}
.cr-meta{text-align:center;margin:0 0 12px;font-weight:700}
.currency-table{table-layout:fixed;font-size:9px}
.currency-table th,.currency-table td{padding:4px 2px;font-size:9px;overflow-wrap:anywhere}
.currency-table th{background:#e8edf5}
.currency-table .in{color:#178148;font-weight:800}
.currency-table .out{color:#c73535;font-weight:800}
.currency-table .balance{color:#178148;font-weight:800}
.currency-table .statement{text-align:right}
.currency-table thead tr:first-child th:nth-child(1){width:9%}
.currency-table thead tr:first-child th:nth-child(2){width:12%}
.currency-table thead tr:first-child th:nth-child(3){width:16%}
.currency-table thead tr:first-child th:nth-child(4){width:7%}
.currency-table thead tr:first-child th:nth-child(5){width:18%}
.currency-table thead tr:first-child th:nth-child(6){width:13%}
.currency-table thead tr:first-child th:nth-child(7){width:25%}
.cr-summary{display:flex;flex-wrap:wrap;justify-content:space-between;gap:8px;border:1px solid #536174;padding:8px;margin-top:10px;font-size:10px;font-weight:800}
.currency-summary-report{page-break-before:always;break-before:page}
.currency-summary-report h2{text-align:center}
.currency-summary-table th,.currency-summary-table td{font-size:10px;padding:7px 4px}
.currency-summary-table .in,.currency-summary-table .balance{color:#178148;font-weight:800}
.currency-summary-table .out{color:#c73535;font-weight:800}
@media print{.currency-report{page-break-after:always;break-after:page}.currency-report:last-child{page-break-after:auto;break-after:auto}}
""".trimIndent()

        return yafacePrintShell("كشف العملات للصندوق", body, store.settings, css)
    }

    /**
     * Exact clone of #dayDetailModal print output (.printing-day, ui.js lines 179-193).
     */
    fun buildDayDetailHtml(store: YafaceStore, dayId: Long): String {
        val dayTitle = StoreRepository.dayName(store, dayId)
        val dPurchases = store.purchases.filter { it.wh == dayId }
        val dExpenses = store.expenseInvoices.filter { it.dayId == dayId }
        val dExpenseRows = dExpenses.flatMap { inv -> inv.lines.map { inv to it } }
        val dSales = store.sales.filter { it.warehouse == dayId }

        val boughtQty = dPurchases.sumOf { it.qty }
        val purTotal = round2(dPurchases.sumOf { it.total })
        val expTotal = round2(dExpenses.sumOf { it.total })
        val sharePerUnit = if (boughtQty > 0.0) expTotal / boughtQty else 0.0

        val purRows = if (dPurchases.isEmpty()) {
            """<tr><td colspan="6">لا توجد مشتريات في هذا اليوم</td></tr>"""
        } else {
            dPurchases.joinToString("") { p ->
                val sup = store.suppliers.find { it.id == p.supplierId }?.name ?: "نقدي"
                val itm = store.items.find { it.id == p.itemId }?.name ?: "—"
                """<tr><td>${escapeHtml(dateValSlash(p.date))}</td><td>${escapeHtml(sup)}</td><td>${escapeHtml(itm)}</td><td>${fmtQty(p.qty)}</td><td>${escapeHtml(fmtMoney(store, p.cost))}</td><td>${escapeHtml(fmtMoney(store, p.total))}</td></tr>"""
            }
        }

        val expRows = if (dExpenseRows.isEmpty()) {
            """<tr><td colspan="5">لا توجد مخروجات في هذا اليوم</td></tr>"""
        } else {
            dExpenseRows.joinToString("") { (inv, l) ->
                """<tr><td>${escapeHtml(dateValSlash(inv.date))}</td><td>${escapeHtml(l.ownerName.ifBlank { "—" })}</td><td>${escapeHtml(l.category)}</td><td>${escapeHtml(l.note.ifBlank { "—" })}</td><td>${escapeHtml(fmtMoney(store, l.amount))}</td></tr>"""
            }
        }

        var distQtySum = 0.0
        var distTotalSum = 0.0
        val distLines = dSales.flatMap { s ->
            s.items.map { line ->
                var q = 0.0
                var v = 0.0
                line.lotAllocations.forEach { a ->
                    val p = store.purchases.find { it.id == a.purchaseId }
                    if (p != null) {
                        q += a.qty
                        v += a.qty * p.cost
                    }
                }
                val n = line.qty
                val buyUnit = if (n > 0.0) (v + max(0.0, n - q) * line.cost) / n else 0.0
                val rowTotal = (buyUnit + sharePerUnit) * n
                distQtySum += n
                distTotalSum += rowTotal
                """<tr><td>${escapeHtml(line.name)}</td><td>${escapeHtml(s.customer.ifBlank { "—" })}</td><td>${fmtQty(n)}</td><td>${escapeHtml(fmtMoney(store, buyUnit))}</td><td>${escapeHtml(fmtMoney(store, sharePerUnit))}</td><td>${escapeHtml(fmtMoney(store, rowTotal))}</td></tr>"""
            }
        }
        val distRowsHtml = if (distLines.isEmpty()) {
            """<tr><td colspan="6">لا يوجد توزيع في هذا اليوم</td></tr>"""
        } else distLines.joinToString("")

        val body = """
<div class="meta-line">عدد فواتير الشراء: ${dPurchases.size} | عدد بنود المخروجات: ${dExpenseRows.size}</div>
<h3 class="sec-h">مشتريات اليوم</h3>
<table class="print-table day-t">
<thead><tr><th>التاريخ</th><th>المورد</th><th>الصنف</th><th>الكمية</th><th>التكلفة</th><th>الإجمالي</th></tr></thead>
<tbody>$purRows</tbody>
</table>
<div class="day-total"><span>إجمالي مشتريات اليوم</span><b>${escapeHtml(fmtMoney(store, purTotal))}</b></div>

<h3 class="sec-h">مخروجات اليوم</h3>
<table class="print-table day-t">
<thead><tr><th>التاريخ</th><th>حساب المخروجات</th><th>نوع المصروف</th><th>البيان</th><th>المبلغ</th></tr></thead>
<tbody>$expRows</tbody>
</table>
<div class="day-total"><span>إجمالي مخروجات اليوم</span><b>${escapeHtml(fmtMoney(store, expTotal))}</b></div>

<h3 class="sec-h">توزيع اليوم</h3>
<table class="print-table day-t">
<thead><tr><th>اسم الصنف</th><th>البياع</th><th>الكمية</th><th>قيمة الشراء للحبة</th><th>قيمة الخرج للحبة</th><th>الإجمالي</th></tr></thead>
<tbody>$distRowsHtml</tbody>
</table>
<div class="day-total"><span>إجمالي توزيع اليوم (${fmtQty(round2(distQtySum))} حبة)</span><b>${escapeHtml(fmtMoney(store, round2(distTotalSum)))}</b></div>
""".trimIndent()

        val css = """
.sec-h{margin:14px 0 4px;font-size:14px;color:#172536;border-right:3px solid #1d3f91;padding-right:8px}
.day-t th{background:#eef3fa;color:#172536;font-size:11px}
.day-t td{font-size:11px}
.day-total{display:flex;justify-content:space-between;align-items:center;border:1px solid #536174;background:#f8fafc;padding:7px 10px;border-radius:4px;font-weight:800;margin-bottom:8px;page-break-inside:avoid}
""".trimIndent()

        return yafacePrintShell("يوم: $dayTitle", body, store.settings, css)
    }

    /**
     * Exact clone of printWarehouseItems (data.js lines 725-730).
     */
    fun buildWarehouseItemsHtml(
        store: YafaceStore,
        dayId: Long,
        items: List<Triple<String, String, Triple<Double, Double, Double>>> // (name, farmer, Triple(qty, cost, share))
    ): String {
        val dayTitle = StoreRepository.dayName(store, dayId)
        val rowsHtml = if (items.isEmpty()) {
            """<tr><td colspan="6">لا توجد مشتريات في هذا اليوم</td></tr>"""
        } else {
            items.joinToString("") { (name, farmer, vals) ->
                val (qty, cost, share) = vals
                val shareR = (share * 100.0).roundToLong() / 100.0
                val totalR = ((cost + share) * 100.0).roundToLong() / 100.0
                """<tr><td>${escapeHtml(name)}</td><td>${escapeHtml(farmer)}</td><td>${fmtQty(qty)}</td><td>${fmtQty(cost)}</td><td>${fmtQty(shareR)}</td><td>${fmtQty(totalR)}</td></tr>"""
            }
        }
        val body = """
<table class="print-table wh-t">
<thead><tr><th>اسم الصنف</th><th>اسم الرعوي</th><th>الكمية</th><th>قيمة الشراء للحبة</th><th>قيمة الخرج للحبة</th><th>الإجمالي للحبة</th></tr></thead>
<tbody>$rowsHtml</tbody>
</table>
""".trimIndent()
        val css = """
.wh-t th{background:#eee;color:#111;border:1px solid #aaa;padding:7px;text-align:right}
.wh-t td{border:1px solid #aaa;padding:7px;text-align:right}
""".trimIndent()
        return yafacePrintShell("أصناف اليوم: $dayTitle", body, store.settings, css)
    }
}
