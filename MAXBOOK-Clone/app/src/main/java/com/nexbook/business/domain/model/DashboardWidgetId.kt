package com.nexbook.business.domain.model

enum class DashboardWidgetId(val defaultTitle: String) {
    WELCOME_BANNER("Welcome Banner"),
    TODAY_OVERVIEW("Today's Overview"),
    QUICK_ACTIONS("Quick Actions"),
    ERP_WORKSPACES("ERP 2.0 Workspaces"),
    FINANCIAL_OVERVIEW("Financial Overview"),
    ALERTS_CARD("Alerts & Drafts"),
    FINANCIAL_CHART("Financial Chart"),
    RECENT_ACTIVITY("Recent Activity");

    companion object {
        val DEFAULT_ORDER: List<DashboardWidgetId> = entries.toList()

        fun parseOrder(csv: String?): List<DashboardWidgetId> {
            val parsed = csv.orEmpty()
                .split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .distinct()
            val missing = DEFAULT_ORDER.filterNot { it in parsed }
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + missing
        }

        fun parseHidden(csv: String?): Set<DashboardWidgetId> =
            csv.orEmpty()
                .split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()

        fun serializeOrder(order: List<DashboardWidgetId>): String =
            order.distinct().joinToString(",") { it.name }

        fun serializeHidden(hidden: Set<DashboardWidgetId>): String =
            hidden.joinToString(",") { it.name }

        fun moveItem(
            order: List<DashboardWidgetId>,
            fromIndex: Int,
            toIndex: Int
        ): List<DashboardWidgetId> {
            if (fromIndex !in order.indices || toIndex !in order.indices || fromIndex == toIndex) return order
            val mutable = order.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            return mutable
        }
    }
}
