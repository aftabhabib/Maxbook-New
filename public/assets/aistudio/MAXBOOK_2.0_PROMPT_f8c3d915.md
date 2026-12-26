# MAXBOOK 2.0 --- Universal ERP Upgrade & Implementation Prompt

**Document type:** Existing-project upgrade and feature-expansion master
prompt\
**Product:** MAXBOOK Business + MAXBOOK CONSOLE\
**Brand tagline:** Next-generation business software.\
**Target:** Production-grade, modular, multi-industry, multi-company,
multi-branch business management and ERP platform\
**Instruction:** Apply this specification to the existing MAXBOOK
Android Studio project and its backend. This is an implementation
prompt, not permission to discard or rewrite working functionality
without an audit.

------------------------------------------------------------------------

# 1. Mission and Role

Act as a principal enterprise software architect, senior Android/Kotlin
engineer, cross-platform architect, backend/API engineer, database
engineer, professional accountant, ERP consultant, inventory and
manufacturing specialist, security engineer, QA lead, product designer
and technical documentation lead.

Upgrade the existing MAXBOOK product into a dependable, extensible and
industry-independent ERP platform that can serve micro-businesses, small
and medium businesses, multi-branch organizations and larger
enterprises.

The product must support retail, wholesale, distribution, restaurants,
manufacturing, construction, trading, e-commerce, professional services,
agencies, logistics, automotive, real estate, education and other
configurable business types.

The goal is not to place every feature on every user's screen. The goal
is to provide one coherent platform with configurable modules, industry
profiles, workflows and permissions.

**Non-negotiable:** Preserve all verified existing functionality,
accounting rules, data, identifiers and working user journeys unless a
documented migration or approved product decision requires a change. Do
not replace real workflows with mock screens, static data or placeholder
buttons.

# 2. Existing Product Baseline --- Preserve

The current product has two separately installable Android applications:

1.  **MAXBOOK Business:** business owner, manager and staff application
    for accounting, sales, purchasing, inventory, POS, reports,
    documents and support.
2.  **MAXBOOK CONSOLE:** platform administration application for tenant
    provisioning, plans, platform billing/accounting, platform reports,
    co-admins and support operations.

Maintain independent application IDs, namespaces, manifests, launcher
activities, Room databases, DataStore preferences, navigation graphs,
Firebase configuration, FileProvider authorities, WorkManager scopes and
release configurations. The apps must communicate through secured shared
backend services, not direct Android-module dependencies.

Retain the existing MAXBOOK brand, palette, typography, navigation
conventions and established visual language. Do not silently rebrand the
product.

Preserve the existing foundations, including: - Kotlin, Jetpack Compose
and Material 3. - Offline-first local persistence and durable
synchronization outbox. - Double-entry accounting and auditable
reversals. - Tenant isolation and server-enforced role-based access. -
Business username/password login provisioned through CONSOLE; no
mandatory Google login for Business. - Isolated demo environment that
cannot affect production tenants. - International phone country
selection and E.164 normalization. - Multi-company support, custom date
ranges and light/dark/system themes. - Support tickets, customer chat,
private admin notes and validated attachments. - PDF, print, CSV and
Excel exports where applicable. - Existing POS, vouchers, reports,
masters, WhatsApp share templates, notifications and backup/restore
workflows.

First inspect the repository, backend, schemas, rules, tests and
documentation. Produce an existing-feature inventory and a gap matrix
before making changes.

# 3. Product Architecture Principles

## 3.1 Modular ERP

Build MAXBOOK around independently configurable business domains:

1.  Financial Management
2.  Sales & CRM
3.  Purchasing & Procurement
4.  Inventory & Warehouse
5.  Retail & POS
6.  Manufacturing & Production
7.  HR & Payroll
8.  Projects & Services
9.  Enterprise & Branch Management
10. Business Intelligence & Analytics
11. Automation & Approval Workflows
12. Documents & Integrations

Modules must have explicit dependencies, permissions, navigation
contributions, data ownership, entitlement requirements and integration
contracts.

A business may enable only the modules it needs. Disabled modules must
not appear as active navigation destinations, quick actions or dashboard
widgets. Direct deep links and API calls must also enforce entitlements
and permissions on the server. Hiding a screen is not authorization.

## 3.2 Shared domain services

Use shared, authoritative domain services for: - Money, currencies,
exchange rates and rounding. - Accounting posting and reversal. - Tax
calculation and tax configuration. - Document numbering. - Inventory
movements and valuation. - Customer/supplier balances. - Approval
workflows. - Audit events. - Entitlement and permission checks. -
Notifications and automation events. - Reporting and exports.

A sale, purchase, POS transaction, expense, payment, return or
production transaction must not implement its own inconsistent
accounting logic. All financial posting must go through the centralized
accounting engine.

## 3.3 Platform readiness

Keep the Android applications fully functional. Design APIs and domain
boundaries so that iOS, web and future desktop clients can use the same
backend and business rules. Do not create separate accounting engines or
divergent databases for each client.

Evaluate Kotlin Multiplatform for reusable Kotlin domain logic where it
is technically justified. Use native platform UI where it provides a
better experience. Do not force a cross-platform rewrite if it risks
current Android stability or data integrity.

# 4. Universal Company Setup and Industry Profiles

Expand company onboarding to include an optional industry profile
wizard.

## 4.1 Industry profile choices

Provide configurable profiles for: - Retail shop and supermarket. -
Wholesale and distribution. - Restaurant, cafe and food service. -
Manufacturing and production. - Construction and contracting. - Trading,
import and export. - E-commerce. - Pharmacy and regulated stock
operations. - Garments and fashion. - Automotive sales and workshop. -
Agency and creative services. - Professional and consulting services. -
Logistics and delivery. - Real estate and property management. -
Education and training. - General business / custom configuration.

## 4.2 Profile behavior

An industry profile may: - Recommend relevant modules. - Configure
dashboard widgets and quick actions. - Provide relevant item attributes
and units. - Enable relevant document types and workflows. - Provide
starter chart-of-account templates for review. - Configure example
categories, tax defaults and reports. - Offer industry-specific
terminology.

It must not silently post opening balances, assume tax compliance, or
impose irreversible accounting policies. All defaults must be reviewable
before activation.

Allow users with permission to change the profile later. Profile changes
must not delete existing records or disable access to historical data.

## 4.3 Universal company settings

Provide configurable: - Legal/trading identity and logo. - Country,
region, address and contact information. - Base and transaction
currencies. - Financial year and accounting basis. - Tax registrations
and tax configuration. - Branches, departments and cost centers. -
Warehouses and POS registers. - Inventory valuation policy. - Document
prefixes and numbering sequences. - Approval levels and thresholds. -
Default accounts and payment methods. - Locale, date format, number
format and time zone. - Invoice, quotation, receipt and statement
templates.

# 5. Financial Management --- Advanced Requirements

Extend the existing double-entry accounting system with the following
capabilities.

## 5.1 General ledger and accounting controls

-   Configurable chart of accounts with parent/child hierarchy and
    account classes.
-   General ledger, account ledger, journal vouchers and recurring
    journals.
-   Opening balances with controlled migration and verification.
-   Accrual and cash-basis configuration where supported.
-   Period locking and controlled reopening.
-   Financial-year closing and opening balance carry-forward.
-   Reversing journals and correction workflows.
-   Multi-company and consolidated reporting.
-   Audit trail for every posted or reversed transaction.
-   Attachment support for source documents.
-   Approval thresholds for sensitive journals and adjustments.

## 5.2 Budgets and cost accounting

-   Annual, quarterly, monthly and custom-period budgets.
-   Budget by company, branch, department, project, account and cost
    center.
-   Budget revisions with approval history.
-   Actual-versus-budget reports.
-   Cost centers and profit centers.
-   Department and project cost allocation.
-   Direct and indirect cost allocation rules.
-   Allocation schedules and traceable journals.
-   Budget alerts and controlled overspend approvals.

## 5.3 Fixed assets

Provide: - Asset register and asset categories. - Acquisition,
capitalization and commissioning. - Location, custodian and department
assignment. - Depreciation methods supported by the configured
accounting policy. - Useful life, residual value and depreciation
schedule. - Impairment, revaluation and disposal workflows where
supported. - Asset transfer and maintenance history. - Asset register,
depreciation and disposal reports. - Accounting integration for
acquisition, depreciation and disposal.

## 5.4 Banking and cash management

-   Multiple bank and cash accounts.
-   Bank statement import using supported formats.
-   Manual and assisted bank reconciliation.
-   Matching rules and duplicate detection.
-   Unmatched transaction queue.
-   Bank charges and interest entries.
-   Cash forecast and cash position.
-   Petty cash funds and replenishment.
-   Cash transfers and approval controls.
-   Reconciliation audit history.

Do not claim direct bank connectivity unless a supported provider
integration is implemented and tested.

## 5.5 Advances, loans and recurring transactions

-   Customer and supplier advances.
-   Employee advances and settlements.
-   Loan register, repayment schedules, interest and outstanding
    balance.
-   Recurring invoices, bills, expenses and journals.
-   Recurrence frequency, start/end dates, next run and pause/cancel
    controls.
-   Idempotent generation to prevent duplicate documents.
-   Reminder and failure history.

## 5.6 Multi-currency

-   Company base currency and foreign-currency transactions.
-   Effective-dated exchange-rate tables with source and user audit.
-   Rate selection and authorized override.
-   Realized and unrealized exchange gain/loss calculations.
-   Foreign-currency receivable/payable aging.
-   Currency revaluation journals.
-   Explicit reporting currency and conversion basis.
-   Never add different currencies as if they were equivalent.

## 5.7 Commission and financial analysis

-   Configurable sales agent, salesperson and referral commissions.
-   Commission basis, eligible products, thresholds and settlement.
-   Gross margin and net profitability analysis.
-   Working capital and liquidity metrics.
-   Expense categorization and trends.
-   Financial ratios with documented formulas.

# 6. Sales, CRM and Customer Management

Create a complete sales lifecycle:

Lead → Opportunity → Quotation → Sales Order → Delivery/Service
Fulfilment → Invoice → Receipt → Statement.

Required screens: - CRM dashboard. - Lead list and lead detail. -
Opportunity pipeline and opportunity detail. - Customer directory and
customer profile. - Customer groups and segments. - Sales quotations. -
Sales orders. - Delivery orders. - Sales invoices. - Sales returns and
credit notes. - Receipts and allocations. - Customer statements. -
Follow-up and activity history. - Sales targets and commission reports.

Required capabilities: - Lead source, owner, status, priority and next
follow-up. - Assignment to sales representatives. - Pipeline stages and
probability. - Customer contacts and multiple addresses. -
Customer-specific price lists and negotiated rates. - Credit limits,
terms and overdue controls. - Customer purchase history and
profitability. - Discounts and promotion eligibility. - Partial
fulfilment and partial invoicing. - Returns linked to original sale. -
Payment reminders and communication history. - Loyalty points and
customer rewards as an optional module. - Customer import/export with
validation.

# 7. Purchasing and Procurement

Implement the procurement lifecycle:

Purchase Requisition → Request for Quotation → Supplier Comparison →
Purchase Order → Goods Received Note → Supplier Bill → Payment.

Required features: - Purchase requisitions and departmental requests. -
Multi-supplier RFQs. - Quotation comparison by price, lead time, terms
and quality. - Supplier approval and preferred-supplier status. -
Purchase order approval workflow. - Partial receipts and backorders. -
Goods Received Note (GRN). - Supplier bill matching against PO and
GRN. - Two-way/three-way matching where configured. - Supplier returns
and debit notes. - Supplier advances and payment allocation. - Supplier
price history and performance. - Procurement contracts and recurring
purchases. - Purchase budget controls. - Outstanding payable and
due-date alerts.

Prevent duplicate supplier invoices using configurable duplicate checks
and reference matching.

# 8. Inventory and Warehouse Management

Extend stock management for both simple and advanced operations.

## 8.1 Product catalog

-   Stock and non-stock products.
-   Services and charge items.
-   SKU, barcode and QR code.
-   Categories, brands, attributes and variants.
-   Size, color, model and other configurable variant attributes.
-   Multiple units of measure and conversion rules.
-   Purchase, sales and transfer units.
-   Multiple price lists.
-   Product bundles, kits and composite products.
-   Images, documents and product descriptions.
-   Tax category and accounting mappings.
-   Reorder thresholds and preferred suppliers.
-   Warranty and service information.

## 8.2 Warehouse operations

-   Multiple warehouses per company and branch.
-   Storage zones, racks, shelves and bins.
-   Bin-level stock balances.
-   Stock transfers and in-transit stock.
-   Stock reservation and allocation.
-   Picking, packing and dispatch.
-   Goods receipt and put-away.
-   Physical stock count and cycle counting.
-   Adjustment reason codes and approvals.
-   Stock movement history.
-   Warehouse-specific reorder rules.

## 8.3 Traceability and valuation

-   Batch and lot tracking.
-   Serial number tracking.
-   Manufacturing and expiry dates.
-   Expiry alerts and stock quarantine.
-   Warranty/serial history.
-   FIFO, weighted-average or other existing supported valuation
    methods.
-   Landed cost allocation.
-   Inventory aging and turnover.
-   Slow-moving and dead-stock identification.
-   Stock valuation by warehouse and date.
-   Traceability from source document to stock movement and accounting
    journal.

Never alter historical valuation silently. Valuation method changes
require a controlled migration and accounting review.

# 9. Retail and Professional POS

Extend POS with: - Multiple terminals and registers. - Cashier shifts
and register permissions. - Touch-friendly product grid and fast
search. - Barcode scanner and manual fallback. - Customer display mode
where supported. - Keyboard shortcuts and configurable hotkeys. - Cash,
card, bank transfer, wallet, voucher and credit tenders as configured. -
Split tender and partial payment. - Park, hold and resume carts. -
Quotes and orders from POS. - Returns, exchanges and refunds linked to
original receipts. - Discount rules and manager overrides. - Promotions
such as Buy X Get Y, bundles and time-limited offers. - Gift cards and
loyalty redemption where enabled. - Layaway/deposit workflows where
enabled. - Weighing scale integration where supported. - Receipt formats
for supported thermal widths. - Cash drawer and printer integration
where supported. - X-report, Z-report and cashier shift
reconciliation. - Paid-in/paid-out and variance explanations. - Offline
sales with safe local numbering and later synchronization.

Prevent duplicate checkout posting during retries. Clearly handle stock
conflicts when offline sales synchronize.

# 10. Manufacturing and Production

Create an optional Manufacturing module.

Required capabilities: - Bill of Materials (BOM), including multi-level
BOM. - BOM versioning and effective dates. - Routing and work centers. -
Production planning and production orders. - Work orders and operation
steps. - Material Requirements Planning (MRP). - Raw material
reservation and issue. - Material returns and substitutions with
authorization. - Work-in-progress tracking. - Finished goods receipt. -
By-products, scrap and wastage. - Labor and machine time. - Direct and
indirect overhead allocation. - Standard and actual production
costing. - Batch/lot traceability. - Quality inspection at receipt and
production stages. - Production scheduling and capacity view. - Variance
analysis and production profitability.

All material consumption and finished-goods movements must create
traceable inventory movements and appropriate accounting postings. Do
not represent MRP as a reliable planning engine until lead times,
demand, open orders, safety stock and supply calculations are
implemented and tested.

# 11. Projects, Contracts and Service Management

Create optional Projects and Services modules for agencies, contractors,
consultants, maintenance companies and service providers.

Required features: - Project register and project profile. - Client and
contract linkage. - Project budgets and cost codes. - Tasks, subtasks,
dependencies and milestones. - Employee and resource assignment. -
Timesheets and billable/non-billable time. - Materials and expense
allocation. - Progress tracking and evidence attachments. - Fixed-price,
milestone, time-and-material and recurring billing. - Project quotations
and change orders. - Job cards and work orders. - Service appointments
and technician scheduling. - Maintenance plans and recurring service. -
Warranty and service history. - Client approval and completion
sign-off. - Project/job profitability and budget variance.

# 12. HR and Payroll

Provide an optional HR module with: - Employee directory and profiles. -
Departments, designations and reporting lines. - Employee documents and
employment history. - Attendance and shift schedules. - Leave types,
balances, requests and approvals. - Holidays and calendars. - Overtime
and timesheets. - Salary structures and pay components. - Allowances,
deductions and configurable benefits. - Employee advances and loan
deductions. - Payroll periods and payroll processing. - Payslips and
payroll registers. - Payroll approval and posting to accounting. -
Employee expense claims and reimbursements. - Performance reviews and
training records. - Resignation, termination and final settlement.

Payroll, labor rules, benefits, tax and statutory deductions must be
country-configurable. Do not hardcode Saudi, Pakistani or any other
country's rules as universal defaults. Require local legal validation
before claiming compliance.

# 13. Enterprise, Multi-Company and Multi-Branch

Add: - Multiple companies under an authorized tenant. - Branches and
locations. - Departments and business units. - Branch-specific
warehouses, registers and staff. - Head-office and branch roles. -
Branch-level budgets and approvals. - Central purchasing and branch
replenishment. - Inter-branch transfers and due-to/due-from accounting
where applicable. - Branch profitability and performance. - Consolidated
reporting with elimination rules where required. - Intercompany
transactions and reconciliation where supported. - Company/branch
switching with visible active context.

Every relevant transaction must store and validate tenant, company,
branch, warehouse, creator and approver identifiers. Enforce data access
on the server.

# 14. Automation and Approval Workflow Engine

Create a configurable workflow engine rather than scattered one-off
notification rules.

## 14.1 Workflow builder

Support: - Event trigger. - Conditions and filters. - Action steps. -
Approval steps. - Assigned role/user/manager. - Amount and risk
thresholds. - Due dates and escalation. - Notifications. - Scheduled
execution. - Pause, resume and deactivate. - Versioning and audit
history.

## 14.2 Starter automation templates

-   Stock below reorder level → create replenishment suggestion and
    notify authorized staff.
-   Invoice overdue → schedule payment reminder.
-   Purchase requisition submitted → route to approver.
-   Purchase order approved → notify procurement and supplier workflow
    owner.
-   Sales order confirmed → reserve stock if policy permits.
-   Product nearing expiry → notify warehouse manager.
-   Cashier closes shift → request reconciliation review when variance
    exceeds threshold.
-   Leave requested → route to manager.
-   Support ticket updated → notify requester.
-   Recurring invoice date reached → generate draft or post only
    according to configured authorization.
-   Period end approaching → notify finance users about closing tasks.

## 14.3 Reliability and controls

-   Idempotent execution.
-   Retry and dead-letter handling.
-   Execution history and error details.
-   Permission checks at trigger and action time.
-   Approval delegation and escalation.
-   No automatic financial posting unless the configured policy
    explicitly authorizes it.
-   Human confirmation for high-risk or irreversible actions.

# 15. Business Intelligence and Advanced Reporting

Create an Executive BI area with configurable widgets and drill-down.

## 15.1 Executive dashboard

-   Revenue, gross profit and net profit.
-   Operating expenses.
-   Cash and bank position.
-   Receivables and payables.
-   Inventory value.
-   Sales growth.
-   Overdue invoices.
-   Best-selling and most profitable products.
-   Top customers and suppliers.
-   Branch and department performance.
-   Budget versus actual.
-   Cash flow forecast, when supported by reliable data.

## 15.2 Analytics

-   Daily, weekly, monthly, quarterly and annual comparisons.
-   Year-over-year and period-over-period analysis.
-   Product and category profitability.
-   Customer and supplier profitability.
-   Inventory turnover and aging.
-   Salesperson and cashier performance.
-   Branch comparison.
-   Expense trends and variance.
-   Project profitability.
-   Production yield and variance.
-   Forecasting with visible assumptions and confidence indicators.

## 15.3 Report builder

Where technically feasible, provide: - Saved report views. - Field
selection. - Filters and grouping. - Sorting and subtotals. - Column
visibility and ordering. - Drill-down to source transactions. -
Scheduled report generation. - Permission-controlled sharing. - PDF,
print, CSV and XLSX exports according to platform support.

Every report must identify company, branch scope, currency, date range,
reporting basis, generation timestamp and filters. Financial reports
must reconcile to posted ledgers. Forecasts must be clearly labeled as
estimates, not actual results.

# 16. AI Business Assistant --- Optional, Governed Capability

Prepare an optional AI assistant that can answer natural-language
questions using only data the signed-in user is authorized to access.

Example questions: - What was our net profit last month? - Which
products generated the highest gross margin? - Which customers have
overdue balances? - Compare sales this month with the previous month. -
What are our largest expense categories? - Which products may need
reordering? - Summarize this branch's performance.

AI capabilities may include: - Financial and operational summaries. -
Expense anomaly flags. - Slow-moving stock insights. - Reorder
suggestions. - Sales trend summaries. - Natural-language report
filters. - Explanation of report variances.

Controls: - Enforce tenant, company, branch and role scope
server-side. - Do not expose private employee, customer or financial
data beyond permissions. - Show the data period and source metrics
behind answers. - Distinguish facts, estimates and recommendations. - Do
not fabricate values when data is missing. - Never autonomously post
journals, invoices, payments, payroll or stock adjustments. - Require
explicit authorized confirmation for any action that changes records. -
Provide AI enable/disable, retention and privacy settings. - Do not send
sensitive data to an external AI provider without explicit product
policy, disclosure and appropriate safeguards.

# 17. MAXBOOK CONSOLE --- SaaS Platform Operations

Expand CONSOLE into a secure platform operations center.

Required areas: - Tenant lifecycle and provisioning. - Built-in and
custom plans. - Feature/module entitlements. - Subscription and renewal
history. - Platform invoices, bills, payments and accounting. - Platform
CRM and tenant communication history. - Support ticket queue,
assignments and private notes. - Platform-wide announcements. - Tenant
usage analytics. - Storage and transaction usage. - Application and
backend health indicators. - Crash/error monitoring integration. -
Backup status and restore operations. - Co-admins, custom roles and
access review. - Admin audit center. - API client and webhook
administration. - Release/version compatibility overview. - Security
alerts and session revocation.

## 17.1 Feature and entitlement management

Create a versioned entitlement model for: - Enabled modules. - User
limits. - Company and branch limits. - Storage quotas. - API usage
limits. - Optional advanced capabilities. - Plan start/end and grace
periods. - Custom entitlements and overrides.

The server must enforce entitlement checks on all protected APIs and
data operations. Client-side hiding is only a UX behavior.

Do not invent plan prices. Do not introduce a purchaser/subscriber
marketplace or paid-app purchaser directory unless separately approved.
Keep platform tenant/subscription administration distinct from any
consumer subscriber concept.

## 17.2 Platform observability

Show operational indicators sourced from real monitoring systems: - API
availability. - Error rates. - Queue/outbox backlog. - Failed jobs. -
Push delivery status where available. - Storage service status. - Recent
deployments. - Security events.

Do not fabricate uptime, health or delivery statistics. Restrict
technical logs and personal data to authorized administrators.

# 18. International Tax, Localization and Compliance

Build a configurable tax and localization framework.

Support: - Country and jurisdiction profiles. - Tax registration
identifiers. - Multiple tax rates and tax categories. - Inclusive and
exclusive tax. - Effective dates. - Exemptions and zero-rated rules. -
Withholding taxes where applicable. - Tax rounding rules. - Tax reports
and audit records. - Localized invoice fields and numbering
requirements. - Currency, time zone, language and regional formatting.

Plan country-specific integrations as separately scoped projects.
Examples may include Saudi VAT and ZATCA e-invoicing, UAE VAT, Pakistan
sales tax and withholding tax, and other jurisdictional requirements.

Do not claim legal or regulatory compliance based only on a configurable
tax rate. Any e-invoicing or government integration requires official
technical specifications, certificates/credentials, environment
separation, validation and jurisdiction-specific testing.

# 19. Integrations and Extensibility

Create a controlled integration framework: - Versioned REST API. -
Authentication and scoped API credentials. - Webhooks with signature
verification. - Retry and delivery logs. - Idempotency keys. - Rate
limiting and abuse protection. - Integration configuration and revoke
controls. - Import/export templates. - Supported accounting, commerce,
payment, logistics and communication connectors where available.

Potential integration categories: - Payment gateways. - E-commerce
platforms. - Online marketplaces. - Shipping and logistics providers. -
Banking data providers. - Email and messaging services. -
Tax/e-invoicing providers. - Barcode and hardware devices.

Do not display an integration as connected until credentials and a real
health check succeed. Never store secrets in plaintext or expose them to
client logs.

# 20. Multi-Platform Readiness

Keep the current Android deliverables as the immediate priority while
preparing shared services for: - Android Business and CONSOLE. - iOS
Business and CONSOLE. - Web Business Portal. - Web Admin Console. -
Future Windows/macOS clients where justified.

Requirements: - One authoritative backend. - Consistent authorization
and business rules. - Versioned API contracts. - Shared document and
report semantics. - Consistent tenant/company/branch context. -
Device-aware sessions. - Responsive web layouts. - Platform-appropriate
accessibility. - Offline capabilities designed per client. -
Compatibility and deprecation policy for APIs.

Do not promise feature parity until each client has passed its own
acceptance tests.

# 21. UX and Navigation Requirements

Retain MAXBOOK's established brand and professional Material 3 design
system.

Implement module-aware navigation: - Show only enabled and authorized
modules. - Keep primary navigation focused on the most frequent
destinations. - Provide searchable module navigation for large
configurations. - Allow dashboard widget customization within role
permissions. - Keep active company and branch visible. - Provide
consistent breadcrumbs/context on expanded layouts. - Preserve
navigation state across configuration changes where appropriate. -
Support compact phones, tablets, landscape and large font scaling. -
Ensure all screens have loading, empty, offline, error,
permission-denied and retry states.

Every new screen must specify: - Purpose and entry point. - Data
shown. - Search, filters and sort. - Form fields and validation. -
Primary and secondary actions. - Role and entitlement requirements. -
Empty/loading/error states. - Offline behavior. - Audit events. -
Backend and database dependencies. - Tests and acceptance criteria.

Do not create decorative dashboards, nonfunctional controls or fake
analytics.

# 22. Database, API and Synchronization Requirements

Before changing schemas, inspect the existing Room and Firestore
structures and all migrations.

Requirements: - Preserve existing identifiers and user data. - Use
additive, forward-only migrations wherever practical. - Export and
commit Room schema snapshots. - Test every supported migration path. -
Use transaction-safe changes for financial posting and aggregate
workflows. - Define tenant/company/branch ownership on all relevant
entities. - Add indexes based on actual query patterns. - Use stable
IDs, timestamps, version fields and tombstones where synchronization
requires them. - Use durable outbox operations and idempotency keys. -
Define conflict policy per domain; do not use blind last-write-wins for
financial records. - Maintain immutable posted financial history. - Use
pagination for large lists and ledgers. - Version APIs and document
request/response contracts. - Validate all inputs server-side. - Apply
least-privilege Firestore and Storage rules or equivalent backend
authorization. - Keep demo data isolated from production. - Provide
encrypted backup and verified restore with rollback.

For multi-device operation, explicitly define behavior for concurrent
edits, duplicate submissions, offline sales, sequence allocation,
approval races and stock availability conflicts.

# 23. Security and Privacy

Treat security as a release gate.

Implement: - Server-side tenant and branch isolation. - Server-side RBAC
and entitlement enforcement. - Secure authentication, password reset and
session revocation. - Optional MFA for privileged users. -
Device/session management. - Secure token storage. - Encryption in
transit and appropriate encryption at rest. - Secret management outside
source control. - Rate limiting and abuse protection. - Audit trails for
sensitive actions. - Export and attachment access controls. - Malware
scanning/quarantine for uploaded files. - Data retention and deletion
policy. - Privacy-conscious notification content. - Backup exclusion or
encryption for sensitive local data. - Security rules emulator tests. -
Dependency and release scanning. - Incident response and recovery
documentation.

Never expose password hashes, authentication tokens, Firebase UIDs,
private admin notes, signing credentials or internal implementation
identifiers in customer-facing UI.

# 24. Testing and Quality Assurance

Add tests for every new domain and workflow.

## 24.1 Accounting and finance

-   Balanced journal posting.
-   Reversal and correction.
-   Multi-currency conversion and revaluation.
-   Rounding and tax.
-   Budget versus actual.
-   Fixed asset depreciation.
-   Bank reconciliation.
-   Period locking and year closing.
-   Consolidated reporting.

## 24.2 Sales and procurement

-   Lead and opportunity lifecycle.
-   Quote-to-order conversion.
-   Partial delivery and invoice.
-   Customer credit limits.
-   Purchase requisition approvals.
-   RFQ comparison.
-   PO/GRN/bill matching.
-   Returns and credit notes.
-   Duplicate document prevention.

## 24.3 Inventory and manufacturing

-   Batch/serial traceability.
-   Expiry and quarantine.
-   Bin transfers and stocktaking.
-   Landed cost.
-   Valuation methods.
-   Negative stock policy.
-   BOM versioning.
-   Material consumption and return.
-   WIP and finished goods.
-   Production cost and variance.

## 24.4 POS, HR and projects

-   Split tender and refund.
-   Offline POS synchronization.
-   Shift close and cash variance.
-   Payroll calculations under configured test rules.
-   Leave and attendance approvals.
-   Timesheet billing.
-   Project budget and profitability.

## 24.5 Platform and security

-   Tenant isolation.
-   Branch and role restrictions.
-   Entitlement enforcement.
-   Session revocation.
-   Workflow retries and idempotency.
-   AI data-scope enforcement.
-   API/webhook security.
-   Backup restore integrity.
-   Attachment scanning and privacy.

## 24.6 UI and accessibility

-   Compact and expanded screen sizes.
-   Light, dark and system themes.
-   Large font scaling.
-   Keyboard and focus behavior.
-   Screen reader labels.
-   No clipped content or inaccessible actions.
-   Navigation for enabled/disabled modules.

Use deterministic fixtures and reconciliation tests. Do not mark a test
as passed unless it was executed and its result recorded.

# 25. Implementation Plan --- Controlled Delivery

Do not attempt an uncontrolled big-bang rewrite. Work in the following
phases.

## Phase 0 --- Repository and product audit

-   Inventory Android modules, backend services, collections, rules,
    functions, schemas, tests and documentation.
-   Map existing features and data flows.
-   Identify incomplete, duplicated, unsafe and placeholder
    functionality.
-   Produce a baseline build/test report.
-   Create a prioritized gap matrix with dependencies and risks.

## Phase 1 --- Architecture and data foundations

-   Define module boundaries and domain contracts.
-   Define tenant/company/branch ownership.
-   Harden authentication, authorization and session lifecycle.
-   Define API versioning and sync contracts.
-   Validate migrations and backup/restore.
-   Establish observability and environments.

## Phase 2 --- Core ERP integrity

-   Centralize accounting posting and reversals.
-   Validate tax, currency and document numbering.
-   Strengthen inventory movement and valuation.
-   Complete sales, purchase and POS lifecycle consistency.
-   Add reconciliation and audit tests.

## Phase 3 --- Universal configuration and enterprise

-   Add industry profiles.
-   Add module configuration and entitlements.
-   Add branches, departments and cost centers.
-   Add enterprise permissions and approval thresholds.
-   Add configurable dashboards and navigation.

## Phase 4 --- Advanced finance, CRM and procurement

-   Budgets, fixed assets, bank reconciliation, advances and loans.
-   CRM, pipeline and customer lifecycle.
-   Procurement, RFQ and supplier comparison.

## Phase 5 --- Advanced inventory, manufacturing and POS

-   Bins, batches, serials, expiry and landed costs.
-   BOM, MRP, production and quality.
-   Advanced retail POS and hardware integrations.

## Phase 6 --- Projects, services and HR

-   Projects, tasks, timesheets, contracts and work orders.
-   Employee management, attendance, leave and payroll.

## Phase 7 --- Automation, BI and AI

-   Workflow engine and approval orchestration.
-   Advanced analytics and report builder.
-   Optional governed AI assistant.

## Phase 8 --- CONSOLE and integrations

-   Entitlement management and tenant operations.
-   Platform observability and support improvements.
-   API, webhooks and external connectors.

## Phase 9 --- Multi-platform readiness and release

-   Validate API contracts for web and iOS clients.
-   Complete Android regression testing.
-   Build and inspect debug/release artifacts.
-   Complete security review, documentation and release report.

For each phase, deliver working software, schema/API changes, tests,
migration notes and a demonstrable acceptance report before moving on.

# 26. Required Engineering Deliverables

Provide: 1. Updated Android Studio project with both independent
applications. 2. Updated backend/API and server functions source. 3.
Database schemas and migration scripts. 4. Firestore/Storage rules or
equivalent authorization policies. 5. Automated unit, integration, UI
and security tests. 6. API and webhook documentation. 7. Module
dependency and architecture diagrams. 8. Industry profile and
entitlement documentation. 9. Updated root README and environment setup
guide. 10. Development, staging and production deployment instructions.
11. QA report with executed test results. 12. Security review and
remaining blocker list. 13. Known limitations and deferred features. 14.
Debug APKs for both Android applications. 15. Release APK/AAB artifacts
when signing credentials are supplied securely. 16. A phased roadmap for
iOS and web clients.

Never include production secrets, keystores, signing passwords, private
keys or real credentials in deliverables.

# 27. Final Acceptance Criteria

The upgrade is accepted only when:

-   Existing verified features still work.
-   No user data is lost during migrations.
-   Business and CONSOLE build independently.
-   Every enabled module has real end-to-end workflows.
-   Disabled modules cannot be accessed through direct API calls.
-   Tenant, company, branch and role isolation is tested.
-   All posted journals balance.
-   Financial reports reconcile to posted ledgers.
-   Stock movements reconcile to source transactions.
-   Offline operations survive process death and synchronize safely.
-   Duplicate retries do not duplicate financial or stock transactions.
-   Workflow actions are auditable and permission-checked.
-   AI cannot access unauthorized data or autonomously post
    transactions.
-   No critical/high security finding remains open.
-   No placeholder controls or fabricated analytics remain.
-   All tests and builds have recorded results.
-   Documentation accurately describes implemented functionality and
    known limitations.

# 28. Required Final Report

At completion, provide an evidence-based report containing:

1.  Existing features audited and preserved.
2.  New features implemented, grouped by module.
3.  Features not implemented and why.
4.  Screens and workflows completed.
5.  Database and API changes.
6.  Migration results and data integrity evidence.
7.  Security controls implemented and test results.
8.  Accounting and inventory reconciliation results.
9.  Offline synchronization and conflict test results.
10. Unit, integration, UI and security test counts.
11. Build outputs, application IDs, versions and artifact sizes.
12. Deployment status for backend services.
13. Known limitations, risks and next-phase roadmap.

Do not claim a feature is complete because a screen exists. Completion
requires a working user journey, persisted data, permission enforcement,
correct domain behavior, error handling and tests.

------------------------------------------------------------------------

# 29. Final Instruction to the Engineering Agent

Begin with a complete audit of the supplied MAXBOOK repository and the
current master specification. Treat this document as an upgrade
specification layered onto the existing product, not as permission to
discard existing requirements.

Create a traceability matrix mapping every requirement to: - Existing
implementation status. - Target module and screen. - Domain use case. -
Database/API changes. - Permissions and entitlements. - Offline/sync
behavior. - Tests. - Acceptance evidence.

Prioritize security, accounting correctness, inventory integrity, data
preservation and reliable workflows over feature count or visual
novelty.

Implement in phases. Do not silently skip requirements, invent
capabilities, fabricate test results, hardcode jurisdictional compliance
or declare production readiness without evidence.

**Deliver MAXBOOK as a modular, configurable and extensible universal
ERP platform --- one trusted business system that adapts to different
industries while preserving one consistent source of financial and
operational truth.**
