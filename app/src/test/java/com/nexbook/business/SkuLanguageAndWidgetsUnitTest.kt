package com.nexbook.business

import com.nexbook.business.data.tools.CsvImportExportManager
import com.nexbook.business.domain.model.DashboardWidgetId
import com.nexbook.business.domain.model.SkuGenerator
import com.nexbook.business.ui.i18n.AppLanguage
import com.nexbook.business.ui.i18n.appStringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkuLanguageAndWidgetsUnitTest {

    @Test
    fun skuGeneratorCreatesReadableUppercaseCodes() {
        val sku = SkuGenerator.generateSku(
            name = "Wireless Headphones",
            category = "Electronics",
            brand = "Sony"
        )
        assertEquals("ELE-SON-WIR-001", sku)
    }

    @Test
    fun skuGeneratorAvoidsCollisionsAndHandlesServices() {
        val existing = listOf("ELE-SON-WIR-001", "ELE-SON-WIR-002")
        val next = SkuGenerator.generateSku(
            name = "Wireless Headphones",
            category = "Electronics",
            brand = "Sony",
            existingSkus = existing
        )
        assertEquals("ELE-SON-WIR-003", next)

        val srv = SkuGenerator.generateSku(
            name = "Consulting Hour",
            category = "Ignored",
            isService = true
        )
        assertTrue(srv.startsWith("SRV-CON-"))
    }

    @Test
    fun skuGeneratorHandlesBlankInputsGracefully() {
        val sku = SkuGenerator.generateSku(name = "")
        assertEquals("GEN-ITM-001", sku)
    }

    @Test
    fun csvImportAutoGeneratesUniqueSkusWhenBlank() {
        val csv = """
            sku,barcode,name,category,unit,salePrice,costPrice,taxRate,reorderPoint,openingQty,valuationMethod
            ,,Wireless Mouse,Electronics,PCS,25,15,10,5,10,WEIGHTED_AVG
            ,,Wireless Mouse,Electronics,PCS,25,15,10,5,10,WEIGHTED_AVG
        """.trimIndent()
        val (items, result) = CsvImportExportManager.parseItemsCsv(
            csvText = csv,
            userId = "u1",
            companyId = "c1",
            defaultWarehouseId = "wh1",
            existingItems = emptyList()
        )
        assertEquals(2, result.importedCount)
        assertEquals(0, result.skippedDuplicates)
        assertEquals("ELE-WIR-001", items[0].sku)
        assertEquals("ELE-WIR-002", items[1].sku)
    }

    @Test
    fun dashboardWidgetsSerializeParseAndBackfillMissing() {
        val custom = listOf(
            DashboardWidgetId.RECENT_ACTIVITY,
            DashboardWidgetId.QUICK_ACTIONS,
            DashboardWidgetId.WELCOME_BANNER
        )
        val csv = DashboardWidgetId.serializeOrder(custom)
        val parsed = DashboardWidgetId.parseOrder(csv)
        assertEquals(DashboardWidgetId.RECENT_ACTIVITY, parsed[0])
        assertEquals(DashboardWidgetId.QUICK_ACTIONS, parsed[1])
        assertEquals(DashboardWidgetId.WELCOME_BANNER, parsed[2])
        assertEquals(DashboardWidgetId.DEFAULT_ORDER.size, parsed.size)

        val moved = DashboardWidgetId.moveItem(parsed, 0, 2)
        assertEquals(DashboardWidgetId.QUICK_ACTIONS, moved[0])
        assertEquals(DashboardWidgetId.RECENT_ACTIVITY, moved[2])

        val hiddenCsv = DashboardWidgetId.serializeHidden(setOf(DashboardWidgetId.FINANCIAL_CHART))
        assertEquals(setOf(DashboardWidgetId.FINANCIAL_CHART), DashboardWidgetId.parseHidden(hiddenCsv))
    }

    @Test
    fun appSupportsTwelveLanguagesWithRtlForUrduAndArabic() {
        assertTrue(AppLanguage.entries.size >= 12)
        assertTrue(AppLanguage.UR.isRtl)
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertFalse(AppLanguage.HI.isRtl)

        assertEquals(AppLanguage.EN, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.UR, AppLanguage.fromCode("ur"))
        assertEquals(AppLanguage.AR, AppLanguage.fromCode("AR"))
        assertEquals(AppLanguage.HI, AppLanguage.fromCode("hi"))

        assertNotEquals(appStringsFor(AppLanguage.EN).tabHome, appStringsFor(AppLanguage.UR).tabHome)
        assertNotEquals(appStringsFor(AppLanguage.EN).tabHome, appStringsFor(AppLanguage.AR).tabHome)
        assertNotEquals(appStringsFor(AppLanguage.EN).tabHome, appStringsFor(AppLanguage.HI).tabHome)
    }
}
