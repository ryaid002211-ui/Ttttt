package com.example

import com.example.data.*
import com.example.ui.PrintHtmlTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DocumentDesignTest {

    @Test
    fun docDesign_roundTripsThroughJsonCodec() {
        val store = createSeedStore()
        store.settings.docDesign = DocumentDesignSettings(
            template = "soft",
            layout = "cards",
            tableBorders = "vertical",
            borderColorMode = "gray",
            cellShape = "separated_rounded",
            cellGap = 6.0,
            headerFooterStyle = "light",
            altRowShade = 18.0,
            cellDensity = "spacious",
            nameAr = "مؤسسة اليافعي",
            nameEn = "AL-YAFEI EST.",
            addressEn = "Yemen - Al Mahrah",
            showTaxNumber = true,
            taxNumber = "123456",
            bodyFont = "Cairo",
            bodyFontSizeDelta = 4.0,
            blueTextColor = "#1D4ED8",
            redTextColor = "#991B1B",
            showRemainingBalance = true,
            debitWord = "عليكم",
            creditWord = "لكم",
            footerText = "شكراً لتعاملكم",
            frameEnabled = true,
            frameStyle = "double",
            watermarkEnabled = true,
            watermarkText = "أصلي",
            customByDoc = mutableMapOf(
                "invoice" to DocTypeDesignOverride(enabled = true, template = "grid", tableBorders = "full")
            ),
            docNotes = mutableMapOf("remit" to "يرجى التأكد من المبلغ قبل المغادرة")
        )

        val encoded = YafaceJsonCodec.encode(store)
        val decoded = YafaceJsonCodec.decode(encoded)
        val d = decoded.settings.docDesign

        assertEquals("soft", d.template)
        assertEquals("cards", d.layout)
        assertEquals("مؤسسة اليافعي", d.nameAr)
        assertEquals("AL-YAFEI EST.", d.nameEn)
        assertEquals("123456", d.taxNumber)
        assertEquals("Cairo", d.bodyFont)
        assertEquals("#1D4ED8", d.blueTextColor)
        assertTrue(d.showRemainingBalance)
        assertEquals("شكراً لتعاملكم", d.footerText)
        assertTrue(d.frameEnabled)
        assertTrue(d.watermarkEnabled)
        assertEquals("أصلي", d.watermarkText)
        assertEquals(true, d.customByDoc["invoice"]?.enabled)
        assertEquals("grid", d.customByDoc["invoice"]?.template)
        assertEquals("يرجى التأكد من المبلغ قبل المغادرة", d.docNotes["remit"])
    }

    @Test
    fun printHtml_appliesDocumentDesignSettings() {
        val store = createSeedStore()
        store.settings.docDesign.apply {
            nameAr = "رياض اليافعي"
            nameEn = "RYAID AL-YAFEI"
            showRemainingBalance = true
            footerText = "تذييل خاص"
            watermarkEnabled = true
            watermarkText = "نسخة أصلية"
            docNotes["voucher"] = "ملاحظة السند"
        }

        val html = PrintHtmlTemplates.buildDesignerSampleHtml(store, "voucher", "سند قبض")
        assertTrue(html.contains("رياض اليافعي"))
        assertTrue(html.contains("RYAID AL-YAFEI"))
        assertTrue(html.contains("الرصيد المتبقي"))
        assertTrue(html.contains("تذييل خاص"))
        assertTrue(html.contains("نسخة أصلية"))
        assertTrue(html.contains("ملاحظة السند"))
    }
}
