package com.nexbook.admin.domain

enum class AdminDashboardWidgetId(val defaultTitle: String) {
    HERO_COMMAND("Command Hero Card"),
    KPI_METRICS("KPI Metrics Grid"),
    SUPPORT_CARD("Support Tickets"),
    PLAN_DISTRIBUTION("Plan Distribution"),
    RECENT_ACTIVITY("Recent Activity");

    companion object {
        val DEFAULT_ORDER: List<AdminDashboardWidgetId> = entries.toList()

        fun parseOrder(csv: String?): List<AdminDashboardWidgetId> {
            val parsed = csv.orEmpty()
                .split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .distinct()
            val missing = DEFAULT_ORDER.filterNot { it in parsed }
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + missing
        }

        fun parseHidden(csv: String?): Set<AdminDashboardWidgetId> =
            csv.orEmpty()
                .split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()

        fun serializeOrder(order: List<AdminDashboardWidgetId>): String =
            order.distinct().joinToString(",") { it.name }

        fun serializeHidden(hidden: Set<AdminDashboardWidgetId>): String =
            hidden.joinToString(",") { it.name }

        fun moveItem(
            order: List<AdminDashboardWidgetId>,
            fromIndex: Int,
            toIndex: Int
        ): List<AdminDashboardWidgetId> {
            if (fromIndex !in order.indices || toIndex !in order.indices || fromIndex == toIndex) return order
            val mutable = order.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            return mutable
        }
    }
}
