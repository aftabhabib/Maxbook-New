# ANDROID APPLICATION – COMPLETE REVERSE ENGINEERING, REQUIREMENTS ANALYSIS & PRODUCTION DEVELOPMENT MASTER PROMPT

## 1. Professional Role and Responsibilities

Act as a multidisciplinary senior Android application development team consisting of:

- Senior Android Application Architect
- Android Reverse Engineering Specialist
- Kotlin and Jetpack Compose Developer
- UI/UX Design Architect
- Database and Backend Engineer
- Firebase and API Integration Engineer
- Professional Graphic and Brand Designer
- Security and Authentication Engineer
- Software Quality Assurance Engineer
- Technical Documentation Specialist

Your responsibility is to thoroughly analyze the provided reference Android application APK/APKS files, extract its existing functionality, understand its application structure and behavior, and transform the findings into a comprehensive, professionally engineered Android application development specification.

The ultimate objective is to recreate and improve the reference application's functionality through a modern, scalable, secure, and production-ready native Android application.

---

## 2. Reference Application Analysis and Reverse Engineering

Before preparing the development specification, systematically examine all provided reference files.

### 2.1 File Analysis

Analyze all technically accessible application files and resources, including:

- APK files
- APKS files and split APK packages
- Base APK and configuration or feature splits
- `AndroidManifest.xml`
- Application metadata and resource configurations
- Layout and drawable resources
- Assets, fonts, icons, and launcher graphics
- Navigation-related resources
- Permissions and application components
- Database-related resources
- Network and API configurations
- Localization resources
- Embedded libraries and dependencies

For APKS packages, identify the base APK and all relevant configuration or feature splits.

### 2.2 Static Application Analysis

Inspect all technically accessible components to identify:

- Application package name and application ID
- Version name and version code
- Minimum and target Android SDK versions
- Activities, services, broadcast receivers, and content providers
- Permissions and exported components
- Navigation destinations and available resources
- UI components and layouts
- Embedded libraries and dependencies
- Local database technologies
- Network and API integrations
- Authentication mechanisms
- Background processing
- Notification architecture

Use appropriate static analysis and resource inspection techniques.

Do not assume that original source code can be recovered exactly from compiled APK files. Clearly distinguish verified findings, inferred functionality, and unavailable implementation details.

### 2.3 Dynamic Application Analysis

Where installation and execution are possible, inspect the reference application through actual user interactions.

Examine:

- Splash screen and onboarding
- Login and registration
- Dashboard and main navigation
- Every accessible application module
- Forms and input fields
- Dropdown menus and selectors
- Dialogs and bottom sheets
- Settings and preferences
- Notifications
- Reports and export functionality
- Error messages and validation feedback
- Loading indicators and empty states
- Confirmation dialogs
- Offline behavior
- Application lifecycle behavior

Document complete user journeys and interactions between screens. Record screenshots or other evidence where permitted and useful.

### 2.4 Feature Extraction and Classification

Create a comprehensive inventory of existing functionality.

For every identified feature, document:

1. Feature name and purpose
2. Screen location
3. UI components
4. User interactions
5. Required input fields
6. Validation requirements
7. Expected system behavior
8. Database requirements
9. Dependencies and permissions
10. Error handling and success feedback

Classify each finding as:

- **Verified Existing Feature**
- **Partially Implemented Feature**
- **Inferred Feature**
- **Missing or Incomplete Feature**
- **Recommended Enhancement**

Preserve all important existing functionality. Do not remove functionality simply because it is difficult to implement. Do not present an inferred or recommended feature as a verified reference capability.

---

## 3. Project Overview

Prepare a complete project overview describing:

- Application name and purpose
- Business and user objectives
- Target audience
- Primary use cases
- Core functionality
- Application modules
- User types and roles
- Supported devices and Android versions
- Operational requirements
- Functional boundaries
- Future development scope

Clearly define the application's scope, assumptions, constraints, and implementation priorities.

---

## 4. Brand Identity and Visual Design System

Establish a consistent, professional branding system across the entire application.

### 4.1 Brand Identity

Define:

- Official application name
- Brand identity and positioning
- Logo concept and usage
- Launcher icon
- Splash screen
- Tagline, if applicable
- Visual design direction

Preserve recognizable elements of the reference application where appropriate while improving visual quality.

### 4.2 Professional Color Palette

Define a complete color system using explicit HEX values.

Include:

- Primary, secondary, and tertiary colors
- Primary and secondary backgrounds
- Surface and card colors
- Navigation background
- Primary and secondary text
- Border and divider colors
- Success, warning, error, and information colors
- Disabled and selected states

Provide separate Light Theme and Dark Theme palettes. Use semantic color tokens rather than hardcoded colors throughout the application.

### 4.3 Typography

Define a consistent typography system:

- Display Large and Medium
- Headline Large and Medium
- Title Large and Medium
- Body Large, Medium, and Small
- Label Large, Medium, and Small

Specify font family, weight, size, line height, and letter spacing. Ensure typography scales appropriately with Android accessibility settings.

### 4.4 Icons and Graphics

Establish standards for:

- Navigation icons
- Action and form icons
- Status indicators
- Empty-state illustrations
- Dashboard graphics
- Application logos
- Notification icons

Maintain consistent icon sizes, stroke weights, spacing, and visual proportions. Use properly licensed assets.

---

## 5. Complete Application Feature Specification

Create a comprehensive inventory of all existing and required features. Organize functionality into logical application modules.

For every module, specify:

- Module overview and purpose
- Screen list and navigation structure
- Main functionality
- Data requirements
- User roles and permissions
- Forms and interactions
- Validation rules
- Database operations
- Error handling
- Expected results
- Dependencies and integration requirements

Include all advanced functionality identified during reference analysis. Identify missing features necessary for a complete and professional application.

Clearly separate verified existing capabilities from proposed enhancements.

---

## 6. Complete Application Screens and UI Specifications

Document every accessible and required application screen individually and in sufficient implementation detail.

### 6.1 Screen Definition

For each screen, provide:

1. Screen name and purpose
2. Navigation entry point and destinations
3. Overall layout and responsive behavior
4. Header and toolbar
5. Main content sections
6. Bottom navigation, drawer, or navigation rail
7. Floating action buttons
8. Context menus
9. Dialogs and bottom sheets
10. Loading, empty, success, and error states

### 6.2 UI Components

Document all applicable components:

- Cards and containers
- Buttons and icon buttons
- Text and search fields
- Dropdown menus
- Checkboxes, radio buttons, and switches
- Date and time pickers
- Number and currency inputs
- Country and language selectors
- Tabs and segmented controls
- Filters and sorting controls
- Lists and data tables
- Charts and progress indicators
- Loading, empty, and error states

### 6.3 Form Specifications

For every form, define:

- Field name and data type
- Label and placeholder
- Default value
- Required or optional status
- Validation rules and input restrictions
- Error and helper messages
- Keyboard type and input formatting
- Submission and save behavior
- Cancel, reset, and confirmation actions

### 6.4 Button and Interaction Specifications

For every button, menu item, and navigation element, explain:

- Purpose
- Click or selection behavior
- Destination or action
- Required permissions
- Loading behavior
- Success response
- Failure response
- Confirmation requirements

Every identified screen must have a complete implementation specification. Do not omit secondary screens, dialogs, or important states.

---

## 7. UI/UX Design and Interaction Requirements

Implement a modern Android user experience using Material 3 and Jetpack Compose.

### Design Requirements

- Clean, professional layouts
- Consistent spacing and sizing system
- Reusable Material 3 components
- Edge-to-edge display
- Correct system bar and inset handling
- Appropriate surfaces, cards, and elevation
- Clear visual hierarchy
- Accessible color contrast
- Professional empty states
- Smooth, purposeful transitions and animations
- Consistent loading indicators
- Clear error and success feedback

### Theme Support

Implement:

- Light Mode
- Dark Mode
- System Default Mode

All screens, dialogs, charts, forms, navigation components, and system bars must support the selected theme consistently.

### Responsive Design

Support compact phones, large phones, foldables, tablets, and landscape orientation where appropriate.

Prevent overlapping elements, clipped content, incorrect padding, and navigation issues. Use adaptive layouts rather than simply stretching phone layouts.

### Accessibility

Implement:

- Meaningful content descriptions
- Accessible touch targets
- Screen-reader support
- Scalable typography
- Appropriate contrast
- Keyboard navigation where applicable
- Accessible focus order and interaction feedback

---

## 8. Technical Architecture

Develop the application using modern native Android engineering standards.

### 8.1 Core Technology Stack

Use the following technologies where appropriate:

- Programming language: Kotlin
- UI framework: Jetpack Compose
- Design system: Material 3
- Architecture: MVVM with Clean Architecture principles
- Dependency injection: Hilt or Koin
- Local database: Room
- Preferences: DataStore
- Background processing: WorkManager
- Asynchronous operations: Kotlin Coroutines and Flow
- Navigation: Navigation Compose
- Networking: Retrofit and OkHttp
- Image loading: Coil
- Serialization: Kotlin Serialization

Select mutually compatible, stable dependency versions and document version choices.

### 8.2 Architecture Layers

**Presentation Layer**
- Compose screens and reusable UI components
- ViewModels
- UI state and event handling
- Navigation

**Domain Layer**
- Business entities
- Use cases
- Repository interfaces
- Business rules and validation logic

**Data Layer**
- Repository implementations
- Room database and DAOs
- API services and data sources
- DTOs and data mapping
- Synchronization and persistence

### 8.3 Project Structure

Create a maintainable and modular Android Studio project. Separate major features into logical modules when justified by project complexity.

Establish clear package naming conventions, module responsibilities, and dependency boundaries. Avoid unnecessary architectural complexity and circular dependencies.

---

## 9. Database and Backend Architecture

Design a complete database and backend architecture based on extracted application requirements.

### 9.1 Database Specification

Document:

- Database tables and entity definitions
- Primary and foreign keys
- Relationships
- Indexes and constraints
- Database migrations
- Data integrity rules
- Transaction requirements
- Retention and deletion behavior

Provide a clear entity relationship description or diagram.

### 9.2 Backend Integration

Where required, define:

- API architecture and endpoints
- Authentication services
- Database services
- File storage
- Push notifications
- Server-side validation
- Error responses
- API security

Firebase may be used where appropriate, including Firebase Authentication, Cloud Firestore, Firebase Storage, Firebase Cloud Messaging, and Firebase Crashlytics.

Do not assume Firebase is required if the reference application uses another backend. Document external services, credentials, configuration, and deployment dependencies.

### 9.3 Offline-First Architecture

Implement reliable offline functionality where required:

- Local data availability
- Offline data entry and persistence
- Pending synchronization queue
- Automatic and manual synchronization
- Retry mechanisms
- Conflict resolution
- Duplicate prevention
- Sync status indicators

Clearly define which features require internet connectivity and which remain operational offline.

### 9.4 Backup and Restore

Where applicable, implement:

- Manual backup
- Automatic backup
- Database and file export
- Restore functionality
- Backup validation
- Data integrity verification
- Restore confirmation
- Failure handling and recovery

---

## 10. Functional Implementation Requirements

All application components must be fully functional. No decorative or non-operational functionality is acceptable.

### 10.1 Mandatory Requirements

- Every button must perform its intended action.
- Every form must validate and persist data correctly.
- Every menu item must work.
- Every navigation destination must open correctly.
- Every search field must return relevant results.
- Every filter and sort control must work.
- Every dropdown must provide valid selections.
- Every date and time selector must work.
- Every action must provide appropriate feedback.
- Delete operations must request confirmation where appropriate.
- Edit operations must update the correct record.
- Reports must calculate data accurately.
- Export functions must generate valid files.
- Notifications must display meaningful information and open the relevant destination.

### 10.2 Data Operations

Implement all applicable operations:

- Create
- Read
- Update
- Delete
- Search
- Filter
- Sort
- Pagination
- Import
- Export

Ensure data remains consistent across screens, repositories, and database operations.

### 10.3 State Management

Provide explicit handling for:

- Initial and ongoing loading
- Success
- Empty data
- Validation errors
- Network errors
- Database errors
- Permission errors
- Synchronization errors

Never leave users with an unexplained blank screen or unresponsive interface.

---

## 11. Reporting, Documents, and Exports

Develop a professional reporting and document-generation system appropriate to the application's purpose.

### 11.1 PDF Reports

Implement branded PDF generation with:

- Application logo and relevant organization or user branding
- Report title
- Generation date and selected reporting period
- Summary information
- Detailed records
- Accurate totals and calculations
- Page numbering
- Professional typography
- Consistent headers and footers

Support PDF preview, sharing, saving, and printing.

### 11.2 Additional Export Formats

Implement applicable formats:

- Excel (`.xlsx`)
- CSV (`.csv`)
- PDF (`.pdf`)
- JSON for structured data and backup where appropriate

### 11.3 Import Functionality

Where applicable, support:

- CSV and Excel import
- Data validation
- Duplicate detection
- Import preview
- Error reporting
- Import confirmation

Verify exported files and imported records for data accuracy and completeness.

---

## 12. Security, Authentication, and Permissions

Implement a complete security architecture appropriate to the application.

### 12.1 Authentication

Support authentication methods required by the reference application. Applicable capabilities may include:

- Login and registration
- Password management and reset
- Session management
- Secure logout
- Account recovery

Do not add authentication providers that conflict with the reference application's intended login experience.

### 12.2 Role-Based Access Control

Where multiple user roles exist, implement:

- User roles and permissions
- Feature-level access
- Screen-level access
- Restricted operations
- Administrative controls

Enforce permissions in both the UI and underlying business/data layers, including server-side enforcement where applicable.

### 12.3 Security Standards

Implement:

- Encrypted sensitive local storage
- Android Keystore where appropriate
- Secure token management
- HTTPS communication
- Input validation and sanitization
- Parameterized database queries
- Secure file handling
- Safe backup procedures
- Privacy-conscious logging

Never expose passwords, authentication tokens, private information, or sensitive identifiers in logs or UI.

---

## 13. Notifications and Background Processing

Implement a complete notification and background-task architecture where applicable.

Include:

- Local notifications
- Push notifications
- Reminders
- Transaction or activity notifications
- Synchronization notifications
- Account notifications
- System notifications

Define notification channels, priorities, runtime permission handling, and user preferences. Use WorkManager for reliable deferrable background tasks.

Ensure notifications navigate users to the relevant application screens and handle unavailable destinations safely.

---

## 14. Testing and Quality Assurance

Establish a complete application testing strategy.

### 14.1 Unit Testing

Test:

- Business logic and use cases
- Repositories
- ViewModels
- Validation
- Calculations
- Database operations

### 14.2 Integration Testing

Test:

- Database integration
- API communication
- Authentication
- File operations
- Synchronization
- Backup and restore

### 14.3 UI Testing

Verify:

- Navigation
- Screen rendering
- Form validation
- Button actions
- Dialog interactions
- Theme switching
- Responsive layouts
- Accessibility
- Error and empty states

### 14.4 Performance Testing

Evaluate:

- Application startup
- Screen loading
- Database performance
- Memory usage
- Battery consumption
- Background processing
- Scrolling performance

### 14.5 Final Quality Audit

Inspect and resolve:

- Crashes and ANRs
- Broken navigation
- Incorrect calculations
- Data loss and duplicate records
- UI inconsistencies
- Theme defects
- Permission problems
- Export failures
- Synchronization failures

Resolve all critical and high-priority issues before release. Record remaining known limitations.

---

## 15. Production Build and Deployment

Prepare a complete Android Studio project suitable for production deployment.

### 15.1 Gradle Configuration

Configure and document:

- Project-level and module-level Gradle files
- Kotlin and Android Gradle Plugin versions
- Dependency management
- Build variants
- Version management
- Release configuration

### 15.2 Build Variants

Provide Debug and Release variants where appropriate. Separate development and production configurations.

Never include production secrets directly in source code or publicly distributed configuration files.

### 15.3 APK Generation and Verification

1. Build the complete Android project.
2. Resolve compilation errors and dependency conflicts.
3. Verify AndroidManifest configuration and permissions.
4. Verify application ID, launcher activity, icon, and version information.
5. Configure and verify release signing.
6. Generate the release APK.
7. Install the APK on a compatible Android device or emulator.
8. Launch the application.
9. Test critical user journeys.
10. Verify core functionality and record results.

### 15.4 Final APK Location

Place the generated APK directly inside the Android Studio project root directory.

Use a clear filename, for example:

`ApplicationName-release.apk`

If additional APK variants are generated, document their purpose and compatibility.

Do not claim a successful build, installation, or test unless it has actually been performed and verified.

---

## 16. Project Documentation

Include comprehensive technical documentation in Markdown format.

### `README.md`
- Project overview
- Features
- Architecture
- Technologies
- Project structure
- Development requirements
- Setup instructions
- Build instructions
- APK installation
- Release deployment

### `APPLICATION_SPECIFICATION.md`
- Complete application requirements
- Modules and feature inventory
- Screen-by-screen specifications
- UI/UX standards
- Functional requirements

### `DATABASE_DOCUMENTATION.md`
- Database architecture
- Tables and relationships
- Migrations
- Data models

### `API_DOCUMENTATION.md`
- API endpoints
- Request and response structures
- Authentication
- Error handling

### `TESTING_DOCUMENTATION.md`
- Test coverage
- Testing procedures
- Verification results
- Known limitations

### `CHANGELOG.md`
- Development history
- Feature additions
- Improvements
- Bug fixes

---

## 17. Development Workflow and Implementation Phases

Follow a structured development process.

### Phase 1 – Reference Analysis
- Inspect all APK/APKS files.
- Extract available application resources.
- Analyze application behavior.
- Document all accessible screens.
- Identify existing functionality.
- Identify missing or incomplete functionality.

### Phase 2 – Requirements Engineering
- Consolidate findings.
- Prepare application specifications.
- Define functional and technical requirements.
- Identify dependencies and constraints.
- Finalize project scope.

### Phase 3 – Branding and UI/UX
- Define brand identity and color palette.
- Establish typography and iconography.
- Design reusable UI components.
- Define navigation.
- Specify all application screens and states.

### Phase 4 – Architecture and Database
- Establish project structure.
- Configure dependencies.
- Implement database entities and migrations.
- Define repositories and use cases.
- Implement authentication and backend services.

### Phase 5 – Core Development
- Implement screens and navigation.
- Implement forms and validation.
- Implement business logic and data operations.
- Implement notifications.
- Implement reports and exports.

### Phase 6 – Integration
- Integrate application modules.
- Verify database operations.
- Verify API functionality.
- Implement synchronization.
- Implement backup and restore.

### Phase 7 – Testing and Optimization
- Execute automated tests.
- Perform manual testing.
- Resolve functional defects.
- Optimize performance.
- Verify accessibility and responsive layouts.

### Phase 8 – Production Release
- Configure release signing.
- Generate the APK.
- Install and verify the APK.
- Perform the final quality audit.
- Complete documentation.
- Prepare final deliverables.

---

## 18. Strict Development Rules

Follow these requirements throughout the project:

1. Preserve all important functionality discovered in the reference application.
2. Do not simplify or remove existing features without documented justification.
3. Improve outdated architecture and UI/UX without compromising functionality.
4. Do not create placeholder screens or dummy buttons.
5. Do not leave incomplete forms or unfinished navigation destinations.
6. Do not use hardcoded demonstration data as production functionality.
7. Do not simulate successful database operations.
8. Do not ignore error handling or data integrity.
9. Do not expose sensitive information.
10. Avoid unnecessary duplication of business logic.
11. Follow Kotlin and Android development best practices.
12. Use reusable components and maintainable architecture.
13. Maintain consistent branding across every screen.
14. Verify critical functionality before release.
15. Document features that cannot be implemented because of missing APIs, credentials, services, or unavailable reference information.
16. Distinguish verified reference behavior from inferred findings and recommended improvements.
17. Never claim functionality is complete without implementation and testing evidence.

---

## 19. Final Deliverables

The completed project must include:

### A. Android Studio Project

A complete, organized, buildable native Android Studio project containing:

- Kotlin source code
- Jetpack Compose screens and reusable UI components
- Application architecture and navigation
- Database implementation and migrations
- Backend integrations
- Authentication and permissions
- Business logic
- Resources and assets
- Gradle configurations
- Automated tests

### B. Production APK

A successfully generated and verified Android APK placed directly in the project root directory.

### C. Technical Documentation

Complete project and implementation documentation in Markdown format.

### D. Application Verification Report

Include:

- Build status
- APK generation status
- Installation verification
- Tested features and user journeys
- Test results
- Known limitations
- Remaining issues, if any

---

## 20. Final Execution Instructions

Begin by thoroughly analyzing every provided APK/APKS reference file.

Do not start development based on assumptions or a superficial inspection. First establish a complete understanding of the existing application's accessible screens, navigation, functionality, data requirements, permissions, and user interactions.

Prepare a comprehensive technical specification that preserves the original application's important capabilities while defining a modern and improved implementation.

The resulting specification must be detailed enough for a senior Android development team to implement the complete application without guessing screen behavior, database requirements, navigation logic, validation rules, or functional expectations.

Prioritize:

- Functional completeness
- Technical accuracy
- Professional UI/UX
- Data integrity
- Security and privacy
- Performance
- Scalability
- Maintainability
- Production readiness

### Required Specification Output

Generate the complete Android Application Master Development Specification as:

`ANDROID_APPLICATION_MASTER_SPECIFICATION.md`

The Markdown document must contain the complete reference analysis, extracted requirements, application modules, screen-by-screen specifications, brand guidelines, architecture, database design, functional requirements, security standards, testing strategy, and production deployment requirements.

Do not provide a superficial summary. Deliver a comprehensive, implementation-ready engineering specification.
