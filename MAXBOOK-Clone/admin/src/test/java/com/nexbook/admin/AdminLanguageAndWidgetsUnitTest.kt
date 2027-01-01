package com.nexbook.admin

import com.nexbook.admin.domain.AdminDashboardWidgetId
import com.nexbook.admin.ui.i18n.AdminLanguage
import com.nexbook.admin.ui.i18n.adminStringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminLanguageAndWidgetsUnitTest {

    @Test
    fun adminWidgetsSerializeParseMoveAndBackfill() {
        val partial = listOf(AdminDashboardWidgetId.PLAN_DISTRIBUTION, AdminDashboardWidgetId.KPI_METRICS)
        val csv = AdminDashboardWidgetId.serializeOrder(partial)
        val parsed = AdminDashboardWidgetId.parseOrder(csv)
        assertEquals(AdminDashboardWidgetId.PLAN_DISTRIBUTION, parsed[0])
        assertEquals(AdminDashboardWidgetId.KPI_METRICS, parsed[1])
        assertEquals(AdminDashboardWidgetId.DEFAULT_ORDER.size, parsed.size)

        val moved = AdminDashboardWidgetId.moveItem(parsed, 1, 0)
        assertEquals(AdminDashboardWidgetId.KPI_METRICS, moved[0])
        assertEquals(AdminDashboardWidgetId.PLAN_DISTRIBUTION, moved[1])

        val hidden = setOf(AdminDashboardWidgetId.RECENT_ACTIVITY)
        assertEquals(hidden, AdminDashboardWidgetId.parseHidden(AdminDashboardWidgetId.serializeHidden(hidden)))
    }

    @Test
    fun adminSupportsTwelveLanguagesWithRtlForUrduAndArabic() {
        assertTrue(AdminLanguage.entries.size >= 12)
        assertTrue(AdminLanguage.UR.isRtl)
        assertTrue(AdminLanguage.AR.isRtl)
        assertFalse(AdminLanguage.EN.isRtl)
        assertFalse(AdminLanguage.HI.isRtl)

        assertEquals(AdminLanguage.EN, AdminLanguage.fromCode(null))
        assertEquals(AdminLanguage.UR, AdminLanguage.fromCode("ur"))
        assertEquals(AdminLanguage.AR, AdminLanguage.fromCode("ar"))
        assertEquals(AdminLanguage.HI, AdminLanguage.fromCode("hi"))

        assertNotEquals(adminStringsFor(AdminLanguage.EN).tabOverview, adminStringsFor(AdminLanguage.UR).tabOverview)
        assertNotEquals(adminStringsFor(AdminLanguage.EN).tabOverview, adminStringsFor(AdminLanguage.AR).tabOverview)
        assertNotEquals(adminStringsFor(AdminLanguage.EN).tabOverview, adminStringsFor(AdminLanguage.HI).tabOverview)
    }
}
