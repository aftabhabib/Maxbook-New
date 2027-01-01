package com.nexbook.business.ui.navigation

import com.nexbook.business.domain.model.ReportType
import com.nexbook.business.domain.model.VoucherType
import kotlinx.serialization.Serializable

sealed interface NexbookRoute {
    // 5 Primary Tabs
    @Serializable data object Home : NexbookRoute
    @Serializable data object Vouchers : NexbookRoute
    @Serializable data object Reports : NexbookRoute
    @Serializable data object Hub : NexbookRoute
    @Serializable data object More : NexbookRoute

    // 20 Secondary Destinations
    @Serializable data class CompanySetup(val companyId: String? = null) : NexbookRoute
    @Serializable data object CompaniesList : NexbookRoute
    @Serializable data class VoucherEditor(
        val voucherId: String? = null,
        val initialType: String = VoucherType.SALES_INVOICE.name
    ) : NexbookRoute
    @Serializable data class VoucherDetail(val voucherId: String) : NexbookRoute
    @Serializable data class ReportDetail(val reportType: String = ReportType.PROFIT_AND_LOSS.name) : NexbookRoute
    @Serializable data object PartiesList : NexbookRoute
    @Serializable data class PartyDetail(val partyId: String) : NexbookRoute
    @Serializable data object InventoryHome : NexbookRoute
    @Serializable data object AccountsList : NexbookRoute
    @Serializable data object PosTerminal : NexbookRoute
    @Serializable data object PosRegisters : NexbookRoute
    @Serializable data object WhatsAppTemplates : NexbookRoute
    @Serializable data object TeamAndRoles : NexbookRoute
    @Serializable data object DocumentsAndImportExport : NexbookRoute
    @Serializable data object BackupAndRestore : NexbookRoute
    @Serializable data object AuditHistory : NexbookRoute
    @Serializable data object SecuritySettings : NexbookRoute
    @Serializable data object PreferencesSettings : NexbookRoute
    @Serializable data object SupportTickets : NexbookRoute
    @Serializable data class SupportTicketDetail(val ticketId: String) : NexbookRoute
    @Serializable data object HelpAndAbout : NexbookRoute
    @Serializable data object ProductTour : NexbookRoute

    // MAXBOOK 2.0 Modular ERP Workspaces
    @Serializable data object ErpModulesHub : NexbookRoute
    @Serializable data object CompanyProfileConfig : NexbookRoute
    @Serializable data object ErpFinance : NexbookRoute
    @Serializable data object ErpSalesProcurement : NexbookRoute
    @Serializable data object ErpOperations : NexbookRoute
    @Serializable data object ErpAutomationBi : NexbookRoute
}
