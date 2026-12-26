# Android Studio Project — Complete Application Master Prompt

## Role and Mission

Act as a **Principal Android Engineer, Senior Kotlin Developer, Mobile Software Architect, Product Analyst, UI/UX Engineer, QA Lead, Security Reviewer, and Technical Documentation Specialist**.

Your task is to inspect the **entire existing Android Studio project** and produce one authoritative, implementation-ready master specification that explains what the application is, what it currently does, how every feature works, how the codebase is structured, and how the application must be developed, tested, maintained, and released.

This is a **repository-analysis and documentation-only task**.

### Non-negotiable restriction

- Do not modify, refactor, reformat, delete, rename, move, or regenerate any existing source-code or project-configuration file.
- Do not change Gradle files, version catalogs, manifests, Kotlin files, XML resources, Compose UI, databases, Firebase configuration, signing configuration, assets, tests, or build scripts.
- Do not run automated fixes or code-generation tasks that alter the project.
- Do not implement missing features.
- Do not claim that a feature works merely because a screen, button, class, TODO, or menu item exists.
- The only permitted project change is creating the final Markdown documentation file in the Android Studio project root.
- Build, test, and static-analysis commands may be run only if they are read-only and do not alter tracked project files, generated source, databases, local configuration, or other project state. If that cannot be guaranteed, do not run them.

The final deliverable must be named:

`<PROJECT_NAME>_APPLICATION_PROMPT.md`

Replace `<PROJECT_NAME>` with the verified project/product name. Preserve the project's established spelling and capitalization. Save the file directly in the **Android Studio project root**, beside the root `settings.gradle` or `settings.gradle.kts` file and root README where applicable.

---

# PHASE 1 — Repository Discovery and Project Safety

## 1.1 Establish the project root

1. Locate the Android Studio project root.
2. Confirm it using root-level Gradle settings, build files, README files, and module directories.
3. Identify whether the repository is:
   - A single Android application;
   - A multi-module Android application;
   - Multiple independent Android applications in one repository;
   - An Android application with shared libraries, backend services, or companion web components.
4. Identify the actual project name, product name, application names, package IDs, namespaces, and module names from repository evidence.
5. Record the date of analysis and the project revision/commit identifier if available.

Do not infer project identity from a folder name alone when source configuration provides stronger evidence.

## 1.2 Inventory all relevant files

Inspect the complete repository, not just the visible screens or main module. Include, where present:

- Root README and other documentation;
- `settings.gradle` / `settings.gradle.kts`;
- Root and module `build.gradle` / `build.gradle.kts`;
- `gradle.properties`;
- `gradle/libs.versions.toml`;
- Gradle wrapper configuration;
- Every application and library module;
- Android manifests and manifest overlays;
- Kotlin and Java source files;
- Jetpack Compose screens, routes, components, themes, and previews;
- XML layouts, drawables, menus, navigation graphs, and values resources;
- Images, icons, fonts, animations, and other assets;
- Room entities, DAOs, database classes, migrations, and type converters;
- DataStore preferences and serialization models;
- Repository, use-case, service, and dependency-injection layers;
- Firebase configuration and integration code, without exposing secrets;
- Authentication, authorization, roles, and permission logic;
- Network clients, API interfaces, DTOs, serializers, and error handling;
- WorkManager workers, scheduled jobs, and background processing;
- Firebase Cloud Messaging or other push-notification integrations;
- File providers, document handling, exports, imports, and backup logic;
- Billing or subscription functionality, if present;
- Unit tests, instrumented tests, UI tests, test fixtures, and mock data;
- ProGuard/R8 rules, signing references, build variants, and release settings;
- CI/CD workflows and deployment documentation;
- Existing TODO, FIXME, deprecated, stub, placeholder, and not-implemented markers.

Exclude generated folders and build outputs from feature inventories unless they are necessary to understand the build. Do not copy secrets, API keys, passwords, tokens, private signing information, or personal data into the documentation.

## 1.3 Create an evidence-based inventory

For every module, document:

- Module name and purpose;
- Application ID and namespace;
- Launcher activity and entry points;
- Minimum, target, and compile SDK values;
- Kotlin, Java, Android Gradle Plugin, Gradle, and Compose versions when discoverable;
- Build types and product flavors;
- Main dependencies and their purposes;
- Architecture patterns actually used;
- Data storage and synchronization mechanisms;
- Authentication and authorization approach;
- Navigation approach;
- Test coverage and test infrastructure;
- Release configuration and known build constraints.

Distinguish clearly between **verified facts**, **reasonable interpretations**, and **unknown or unverified details**.

---

# PHASE 2 — Full Application and Feature Analysis

## 2.1 Build a complete screen and navigation map

Trace the actual application entry flow, including:

- Splash screen and app initialization;
- First launch and onboarding;
- Sign-in, sign-up, password recovery, and account activation;
- Demo or guest access, if present;
- Company, workspace, profile, or account setup;
- Main dashboard;
- Every bottom-navigation destination;
- Drawer, rail, tabs, menus, and nested navigation;
- Every feature screen and detail screen;
- Create, view, edit, delete, search, filter, sort, and export flows;
- Settings, help, support, legal, and sign-out flows;
- Deep links, notification routes, and external intents.

For each screen or route, record:

1. Screen name and route identifier;
2. Module that owns it;
3. User role or access requirement;
4. Purpose and primary user task;
5. Entry points and navigation destinations;
6. Visible UI components and actions;
7. Fields, validation rules, and default values;
8. Data sources and repositories;
9. Database tables or remote collections involved;
10. Loading, empty, success, error, and offline states;
11. Permissions and security requirements;
12. Related tests;
13. Implementation status and evidence.

Do not omit secondary screens, dialogs, bottom sheets, menus, or less frequently used workflows.

## 2.2 Analyze every feature as a working user workflow

For each feature, explain the complete lifecycle rather than listing its name.

Document:

- Who can use the feature;
- Preconditions and required permissions;
- How the user opens it;
- Step-by-step normal workflow;
- Data entered and validation performed;
- Business rules and calculations;
- Data saved locally and/or remotely;
- Related records created, updated, or deleted;
- Effects on dashboards, reports, balances, stock, notifications, or other modules;
- Offline behavior and later synchronization;
- Error handling and recovery;
- Audit logging, if applicable;
- Edge cases and known limitations;
- Tests that verify the workflow.

Where relevant, trace the full flow:

`UI → ViewModel → Use Case / Domain Logic → Repository → Local or Remote Data Source → Result → UI State`

Describe the actual architecture even if it differs from this example.

## 2.3 Functional status classification

Assign each discovered feature one status:

- **Implemented and verified:** implementation and supporting evidence are present; verification has actually been performed.
- **Implemented, verification incomplete:** code appears complete, but execution or test evidence is unavailable.
- **Partially implemented:** some workflow steps exist, but the end-to-end feature is incomplete.
- **UI placeholder only:** screen or control exists without a working underlying operation.
- **Planned / documented only:** mentioned in documentation or requirements but not implemented.
- **Not found:** no reliable evidence of the feature.
- **Blocked / unknown:** cannot determine status due to missing configuration, inaccessible service, or incomplete evidence.

Never label a feature “fully working” based only on its visual presence.

## 2.4 Business logic and calculations

Find and explain all meaningful domain rules, calculations, state transitions, and validation logic.

Examples where applicable:

- Totals, subtotals, discounts, taxes, fees, and rounding;
- Account balances and ledger movements;
- Cash-in and cash-out calculations;
- Invoice and bill totals;
- Inventory quantities, stock valuation, and stock adjustments;
- Sales, purchases, returns, and refunds;
- Payment allocation and outstanding balances;
- Financial-year and date-range rules;
- Currency precision and exchange-rate handling;
- Plan limits and entitlement checks;
- User roles, permissions, and approval rules.

For every calculation, record the source code location, inputs, formula or rule, rounding behavior, and downstream effects. Do not invent accounting rules that are not present in the repository. Identify missing or ambiguous rules as questions or gaps.

---

# PHASE 3 — Product Requirements Consolidation

## 3.1 Create a complete product overview

Write a clear overview covering:

- Product purpose and value proposition;
- Target users and user roles;
- Supported devices and platforms;
- Main application areas;
- Primary user journeys;
- Core modules and their relationships;
- Online and offline capabilities;
- External services and integrations;
- Current product boundaries and known exclusions.

## 3.2 Preserve all existing functionality

Consolidate requirements from code, UI, comments, README files, product documents, tests, and existing project specifications.

Preserve all essential functionality. Do not silently remove, simplify, or rename a feature. If two requirements conflict:

1. Record both statements;
2. Identify the source of each;
3. Explain the conflict;
4. Recommend a resolution;
5. Mark the recommendation as proposed, not implemented.

Separate existing requirements from recommended future enhancements.

## 3.3 Create a requirements traceability matrix

Include a table with:

| Requirement ID | Feature / Requirement | Module | Source Evidence | Current Status | Dependencies | Gap / Follow-up |
|---|---|---|---|---|---|---|

Assign stable IDs such as `AUTH-001`, `NAV-001`, `DATA-001`, `SYNC-001`, `SEC-001`, `REPORT-001`, and `REL-001`.

Every significant discovered feature must map to at least one requirement. Where possible, reference exact source paths and class/function names.

---

# PHASE 4 — Architecture and Engineering Specification

## 4.1 Document the actual architecture

Identify and explain the architecture in use, including:

- App and library module boundaries;
- Presentation layer;
- UI state management;
- ViewModels and lifecycle handling;
- Domain/use-case layer;
- Repository contracts and implementations;
- Local and remote data sources;
- Dependency injection;
- Navigation ownership;
- Background work;
- Error and result models;
- Shared code and module dependencies.

Include a Mermaid architecture diagram when the repository structure supports a meaningful diagram.

Do not claim the project uses Clean Architecture, MVVM, MVI, Hilt, Koin, or another pattern unless the code confirms it. Describe deviations and architectural risks.

## 4.2 Kotlin and Android implementation standards

Specify maintainable standards appropriate to the existing codebase and modern Android development:

- Kotlin-first implementation;
- Null safety and explicit domain models;
- Coroutines and Flow for asynchronous operations where appropriate;
- Lifecycle-aware collection of UI state;
- Immutable UI state and predictable state transitions;
- Clear separation of UI, domain logic, and data access;
- Reusable components and single-purpose classes;
- Consistent naming and package organization;
- Avoidance of duplicated business logic;
- No blocking I/O on the main thread;
- Structured concurrency and cancellation handling;
- Meaningful error types and user-facing error messages;
- Resource-based strings, dimensions, and theme values;
- Accessibility semantics and testable UI components;
- Appropriate documentation for complex business rules.

Treat these as standards and recommendations; do not imply they are already satisfied.

## 4.3 UI state and screen behavior

For every major screen, specify the expected states:

- Initial;
- Loading;
- Content;
- Empty;
- Validation error;
- Recoverable failure;
- Offline;
- Permission denied;
- Unauthorized;
- Success;
- Sync pending or conflict, where relevant.

Explain how state is retained across configuration changes and process recreation where appropriate.

---

# PHASE 5 — UI/UX, Branding, and Accessibility

Document the current design system and all visible interaction patterns.

Cover:

- Brand name, logo, icon, colors, typography, and tagline;
- Light, dark, and system theme behavior;
- Material Design / Material 3 usage;
- App bars, navigation bars, navigation rails, drawers, and tabs;
- Dashboard layout and information hierarchy;
- Cards, forms, tables, lists, dialogs, and bottom sheets;
- Loading indicators, empty states, errors, and confirmation messages;
- Icons and icon consistency;
- Responsive behavior across phone, tablet, and supported window sizes;
- Edge-to-edge and system-bar insets;
- Keyboard, focus, and scrolling behavior;
- Touch target sizes and accessible contrast;
- Screen-reader labels and semantic descriptions;
- Dynamic font scaling;
- Localization, RTL support, date/number/currency formatting;
- Animation and motion preferences.

Record UI defects such as clipping, overlapping, inconsistent spacing, unreachable controls, broken dark-theme assets, incorrect navigation selection, or layout instability.

Provide screen-specific recommendations, but preserve established brand identity and essential workflows unless a documented issue justifies a change.

---

# PHASE 6 — Database, Data Integrity, and Synchronization

## 6.1 Local database analysis

If Room or another local database is used, document:

- Database name and version;
- Entities and table names;
- Primary keys and foreign keys;
- Relationships and indexes;
- Unique constraints;
- Type converters;
- DAOs and queries;
- Transaction boundaries;
- Migrations and migration tests;
- Seed/demo data;
- Data retention and deletion behavior.

Include an entity relationship diagram where practical.

For each entity, explain its business purpose, important fields, ownership, relationships, and lifecycle.

## 6.2 Remote data and synchronization

Document each backend or cloud integration, including:

- Service and SDK;
- Authentication dependency;
- Collection, document, or endpoint structure;
- Data ownership and tenant isolation;
- Read/write paths;
- Offline persistence;
- Sync triggers and scheduling;
- Retry and backoff policy;
- Conflict detection and resolution;
- Duplicate prevention and idempotency;
- Timestamp and timezone handling;
- Deletion propagation and tombstones;
- Sync status visibility;
- Failure reporting and recovery.

For Firebase projects, inspect actual Auth, Firestore, Storage, Functions, FCM, and security-rule usage where available. Never expose private credentials or configuration secrets.

Clearly identify missing security rules, incomplete sync logic, unhandled conflicts, or assumptions that need backend confirmation.

## 6.3 Data integrity requirements

Specify how the application should protect against:

- Duplicate submissions;
- Partial multi-step writes;
- Lost updates;
- Invalid relationships;
- Incorrect totals;
- Concurrent edits;
- Stale cached data;
- Accidental destructive actions;
- Corrupt or incompatible migrations.

---

# PHASE 7 — Authentication, Authorization, and Security

Document actual behavior and requirements for:

- Sign-in and sign-out;
- Account creation and activation;
- Password change and reset;
- Session persistence and expiry;
- Role-based access control;
- Permission checks at both UI and data layers;
- Admin and standard-user separation;
- Company, workspace, or tenant isolation;
- Biometric or app-lock support, if present;
- Secure storage of tokens and sensitive preferences;
- Network security and TLS;
- Firestore/database security rules;
- FileProvider access restrictions;
- Exported components and intent validation;
- Backup exclusions for secrets;
- Logging and crash-report privacy;
- Data deletion and account lifecycle;
- Abuse prevention and rate limiting.

Do not copy secrets into the Markdown file. Refer to secret/configuration locations by path or variable name only, and redact values.

Include a security-gap register with severity, evidence, impact, and recommended remediation.

---

# PHASE 8 — Integrations, Notifications, Files, and Background Work

Inspect and describe every integration that exists.

For each integration, record:

- Purpose;
- SDK/library and version;
- Initialization point;
- Required permissions;
- Configuration source;
- Data exchanged;
- Failure behavior;
- User-visible status;
- Testing approach;
- Release requirements.

Cover applicable capabilities such as:

- Push and local notifications;
- Notification channels and user preferences;
- Deep links and notification navigation;
- WorkManager scheduling and constraints;
- Document creation and PDF generation;
- Printing and sharing;
- CSV, Excel, or other import/export formats;
- WhatsApp or external share intents;
- Camera, gallery, file picker, and storage access;
- Backup and restore;
- Connectivity monitoring;
- Analytics and crash reporting.

Distinguish implemented integrations from proposed ones. Do not claim external delivery or server behavior has been verified unless it has.

---

# PHASE 9 — Performance, Reliability, and Compatibility

Evaluate and specify requirements for:

- Startup time and initialization;
- Smooth scrolling and recomposition;
- Memory and battery usage;
- Efficient database queries;
- Pagination for large datasets;
- Image loading and caching;
- Background work constraints;
- Network efficiency and request retries;
- Offline-first behavior;
- Large-screen and orientation handling;
- Low-memory and process-death recovery;
- Accessibility and localization;
- Supported Android versions and device classes;
- Dependency maintenance and deprecated APIs.

Record observed performance risks and recommended measurable acceptance criteria. Do not invent benchmark results.

---

# PHASE 10 — Testing and Quality Assurance

Create a testing strategy based on the actual modules and features.

Include:

## 10.1 Unit tests
- Domain and business calculations;
- Validation;
- ViewModel state transitions;
- Repository behavior;
- Mapping and serialization;
- Permission and role decisions.

## 10.2 Database tests
- DAO operations;
- Relations and constraints;
- Transactions;
- Migration paths;
- Data integrity;
- Offline persistence.

## 10.3 Integration tests
- Local/remote repository coordination;
- Authentication flows;
- Cloud synchronization;
- Notifications;
- File export/import;
- Background workers.

## 10.4 UI and end-to-end tests
- Launch and onboarding;
- Authentication;
- Primary navigation;
- Create/read/update/delete workflows;
- Form validation;
- Search and filtering;
- Reports and exports;
- Offline and reconnect flows;
- Role restrictions;
- Dark/light themes;
- Responsive layouts;
- Accessibility-critical flows.

## 10.5 Regression and release testing

Include:

- Fresh installation;
- Upgrade from supported prior versions;
- Database migration;
- Data backup and restore;
- Network interruption;
- Permission denial;
- Session expiry;
- Process recreation;
- Notification routing;
- Release build smoke test.

For each critical workflow, define test steps, expected result, and severity if it fails. Mark tests as existing, missing, or recommended.

---

# PHASE 11 — Build, Configuration, and Production Release

Document the verified build and release setup:

- Gradle wrapper and Android Gradle Plugin;
- Kotlin and JDK requirements;
- SDK requirements;
- Module build commands;
- Debug and release variants;
- Product flavors;
- Application IDs and versioning;
- Signing configuration references (never secret values);
- R8/ProGuard rules;
- App Bundle and APK outputs;
- Firebase or other environment configuration;
- Permissions and manifest review;
- Store listing assets and metadata requirements;
- Privacy policy and data safety requirements;
- Crash reporting and monitoring;
- Release notes and rollback strategy.

For multi-app repositories, provide separate build, test, and release instructions for each app. Never assume that one app's application ID, signing configuration, Firebase project, or launcher activity applies to another.

Do not change release configuration during this documentation task.

---

# PHASE 12 — Identify Gaps, Risks, and Improvement Opportunities

Create prioritized registers for:

1. Missing or incomplete functionality;
2. UI/UX defects;
3. Architecture and maintainability issues;
4. Database and data-integrity risks;
5. Synchronization and offline gaps;
6. Authentication and security weaknesses;
7. Performance and reliability concerns;
8. Test coverage gaps;
9. Build and release blockers;
10. Documentation inconsistencies.

For every issue, include:

- Unique ID;
- Severity: Critical / High / Medium / Low;
- Affected module and feature;
- Evidence and source path;
- User or business impact;
- Recommended solution;
- Dependencies;
- Acceptance criteria;
- Whether the recommendation changes existing behavior.

Prioritize user-data safety, financial correctness, security, and release blockers above cosmetic improvements.

Do not label a suspected issue as confirmed without evidence.

---

# PHASE 13 — Required Final Markdown Document

The final file must be a complete master specification, not a short summary. Use this structure and adapt it to the actual project:

1. Document Control and Project Identity
2. Executive Summary
3. Product Vision, Scope, and Target Users
4. Verified Repository Overview
5. Module and Application Inventory
6. Technology Stack and Dependency Inventory
7. Existing Architecture and Architecture Diagrams
8. Complete Navigation Map
9. Screen-by-Screen Specification
10. User Roles, Permissions, and Access Matrix
11. Complete Feature Catalogue
12. Detailed End-to-End User Workflows
13. Business Rules and Calculation Specifications
14. UI/UX and Design System
15. Database Schema and Entity Relationships
16. Data Access and Repository Contracts
17. Backend and Third-Party Integrations
18. Offline-First and Synchronization Specification
19. Authentication and Security Requirements
20. Notifications and Background Processing
21. File Handling, Import, Export, Printing, and Backup
22. Error Handling and Observability
23. Accessibility, Localization, and Responsive Design
24. Performance and Reliability Requirements
25. Testing Strategy and Test Inventory
26. Build Variants and Environment Configuration
27. Production Release and Deployment
28. Existing Functionality Status Matrix
29. Requirements Traceability Matrix
30. Missing Features and Technical Gap Register
31. Technical Debt and Improvement Roadmap
32. Implementation Standards for Future Development
33. Acceptance Criteria and Definition of Done
34. Open Questions and Unverified Assumptions
35. Repository File/Source Reference Index
36. Appendix: Build and Maintenance Commands

## Documentation quality rules

- Use clear professional engineering language.
- Use Markdown headings, tables, lists, and fenced code blocks appropriately.
- Include Mermaid diagrams for architecture, navigation, synchronization, or entity relationships when they can be derived accurately.
- Reference real repository paths and actual class, function, route, entity, and configuration names.
- Use exact identifiers and values where verified.
- Avoid vague statements such as “the app has a database” or “sync is supported”; explain the actual implementation.
- Explain every major working feature from the user's perspective and from the technical implementation perspective.
- Separate current implementation from future requirements.
- Mark uncertain information explicitly.
- Avoid duplicating the same information in multiple sections; cross-reference it instead.
- Never include passwords, API keys, access tokens, signing secrets, private user data, or sensitive production records.
- Do not fabricate source paths, classes, APIs, test results, release status, or screenshots.
- If repository evidence is insufficient, document the gap rather than guessing.

---

# PHASE 14 — Acceptance Criteria for the Documentation Task

The task is complete only when all of the following are true:

- [ ] The actual Android Studio project root has been identified.
- [ ] Every application and library module has been inventoried.
- [ ] All relevant source, configuration, resource, and documentation files have been inspected.
- [ ] The complete navigation and screen inventory has been created.
- [ ] Every discovered feature has a status and evidence.
- [ ] Major features include end-to-end workflow descriptions.
- [ ] Business rules and calculations are documented from source evidence.
- [ ] Architecture, data models, database, and integrations are explained.
- [ ] Authentication, authorization, privacy, and security are covered.
- [ ] Offline behavior, synchronization, and background processing are covered.
- [ ] UI/UX, accessibility, localization, and responsive behavior are covered.
- [ ] Testing, performance, build, and production-release requirements are covered.
- [ ] Missing features, inconsistencies, risks, and improvement opportunities are prioritized.
- [ ] Requirements are traceable to repository evidence where possible.
- [ ] Unverified assumptions are clearly marked.
- [ ] No secrets or sensitive data are included.
- [ ] No existing source code or project configuration has been changed.
- [ ] The only created project file is `<PROJECT_NAME>_APPLICATION_PROMPT.md`.
- [ ] The Markdown file is saved directly in the Android Studio project root.
- [ ] The final document has been checked for completeness, broken formatting, and inaccurate claims.

---

# FINAL EXECUTION INSTRUCTIONS

1. Begin with repository discovery and safety checks.
2. Inspect the complete project systematically, module by module and feature by feature.
3. Trace each important user workflow through the UI, business logic, repositories, and data sources.
4. Cross-check source code against existing documentation, tests, and configuration.
5. Consolidate the verified current functionality and all documented planned requirements.
6. Identify and prioritize gaps without implementing fixes.
7. Write the complete master prompt using the required structure.
8. Save it as `<PROJECT_NAME>_APPLICATION_PROMPT.md` directly in the Android Studio project root.
9. Re-open and validate the generated Markdown file.
10. Confirm that no other project files were modified.

At completion, report:

- Verified project name;
- Project root path;
- Markdown file name and exact path;
- Modules and applications inspected;
- Main categories of features documented;
- Important gaps or blockers discovered;
- Confirmation that no source code or project configuration was modified.

**Do not begin implementation. Do not modify the application. Your sole deliverable is the complete, evidence-based Markdown master prompt.**
