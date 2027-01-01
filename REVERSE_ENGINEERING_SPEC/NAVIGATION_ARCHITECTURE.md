# 6. NAVIGATION_ARCHITECTURE.md — Complete Navigation Graphs

Both apps use **Jetpack Navigation Compose `2.8.9`** with `@Serializable` type-safe route keys (`kotlinx.serialization`). Top-level authentication/lock gates use state switching inside `MainActivity` and `AdminMainActivity`.

## 6.1 `:app` — MAXBOOK Navigation Flow (`NexbookRoutes.kt`, `NexbookAppShell.kt`)

```mermaid
flowchart TD
    Launch[MainActivity] --> Splash[BusinessAnimatedSplashOverlay]
    Splash --> Gate{Locked / Blocked?}
    Gate -- Yes --> LockScreen[BlockedBusinessGate]
    Gate -- No --> Session{BusinessSession?}
    Session -- Null --> Auth[AuthScreen + AccountRecoveryDialog]
    Auth -- Demo --> DemoDB[nexbook_demo.db] --> Shell
    Auth -- Login/Google --> CompanyCheck{Active Company?}
    CompanyCheck -- No --> Setup[CompanySetupScreen] --> Shell
    CompanyCheck -- Yes --> Shell[NexbookAppShell NavHost]

    Shell --> T1[Home]
    Shell --> T2[Vouchers]
    Shell --> T3[Reports]
    Shell --> T4[Hub]
    Shell --> T5[More]

    T1 --> PosTerminal
    T1 --> VoucherEditor
    T1 --> SupportTickets
    T2 --> VoucherEditor
    T2 --> VoucherDetail
    T3 --> ReportDetail
    T4 --> PartiesList --> PartyDetail
    T4 --> InventoryHome
    T4 --> AccountsList
    T5 --> PosRegisters
    T5 --> WhatsAppTemplates
    T5 --> CompaniesList --> CompanySetup
    T5 --> TeamAndRoles
    T5 --> DocumentsAndImportExport
    T5 --> BackupAndRestore
    T5 --> AuditHistory
    T5 --> SecuritySettings
    T5 --> PreferencesSettings
    T5 --> SupportTickets --> SupportTicketDetail
    T5 --> HelpAndAbout
    T5 --> ProductTour
    T5 --> ErpModulesHub
    ErpModulesHub --> CompanyProfileConfig
    ErpModulesHub --> ErpFinance
    ErpModulesHub --> ErpSalesProcurement
    ErpModulesHub --> ErpOperations
    ErpModulesHub --> ErpAutomationBi
```

### Route Arguments (`NexbookRoutes.kt`)
- `CompanySetup(companyId: String? = null)`
- `VoucherEditor(voucherId: String? = null, initialType: String = SALES_INVOICE)`
- `VoucherDetail(voucherId: String)`
- `ReportDetail(reportType: String = PROFIT_AND_LOSS)`
- `PartyDetail(partyId: String)`
- `SupportTicketDetail(ticketId: String)`
- All remaining 27 routes are zero-argument `@Serializable data object` keys.

## 6.2 `:admin` — MAXBOOK CONSOLE Navigation Flow (`AdminAppShell.kt`)

```mermaid
flowchart TD
    Launch[AdminMainActivity] --> Splash[AdminAnimatedSplashOverlay]
    Splash --> AuthCheck{FirebaseUser + Admin Verified?}
    AuthCheck -- No --> AdminAuth[AdminAuthScreen]
    AdminAuth -- Verified --> AdminShell[AdminAppShell NavHost]
    AuthCheck -- Yes --> AdminShell

    AdminShell --> O[AdminOverviewRoute]
    AdminShell --> U[BusinessUsersRoute]
    AdminShell --> B[AdminBillingRoute]
    AdminShell --> A[AdminAccountingRoute]
    AdminShell --> M[AdminMoreHubRoute]

    M --> P[PlansDesignerRoute]
    M --> R[AdminReportsRoute]
    M --> H[SubscriptionHistoryRoute]
    M --> Ops[PlatformOpsRoute]
    M --> S[AdminSettingsRoute]
    M --> ST[AdminSupportTicketsRoute] --> STD[AdminSupportTicketDetailRoute]
    O --> ST
    O --> U
```

## 6.3 Back-Stack & State Restoration Rules
- Primary tab switches preserve tab state using Navigation Compose `saveState = true`, `restoreState = true`, and `launchSingleTop = true`.
- Bottom navigation bar appears on the 5 primary tabs and hides on focused detail/editor routes (e.g., `VoucherEditor`, `PosTerminal`, `SupportTicketDetail`, `ProductTour`).
- All form/editor dialogs hold local Compose state inside `Dialog` composables, while screen state survives configuration changes via `NexbookViewModel` / `AdminViewModel` (`StateFlow`).
- On `AdminMainActivity`, `suppressAutoOneTap` prevents immediate re-triggering of Google One-Tap after user cancellation or verification failure.
