# PHARMIO PHARMACY MANAGEMENT SYSTEM
## Updated Project & UI Development Specification

## 1. Project Overview

Pharmio is a Java Desktop Application for managing the internal operations of a retail pharmacy in Can Tho, Vietnam.

The system supports the management of medicines, dietary supplements, suppliers, customers, employees, inventory, sales, and business reports.

The application is developed for internal pharmacy employees and runs on a single computer.

### Technology Stack
- Programming Language: Java
- UI Framework: JavaFX
- Database: Microsoft SQL Server (Local)
- Database Connectivity: JDBC
- Architecture: Three-Layer Architecture
- UI Design: Modern Minimalist – White & Blue

### Current Implementation Status
- **UI & Database Integration:** The 6 core modules (Login, Dashboard & Reports, User Accounts, Medicines, Categories, Suppliers, Customers) are implemented with JavaFX + Lucide Icons and connected to local SQL Server (`PharmioDB`) via JDBC DAOs (`com.pharmio.dao`).
- **Database Scripts:** Schema in `database/db.sql` and seed data in `database/seed.sql`.
- **Entities & ViewModels:** 22 database entities in `com.pharmio.model.entity` and JavaFX UI ViewModels in `com.pharmio.model`.

## 2. Important Development Strategy

**Development must follow a UI-first approach.**

The first development stage focuses exclusively on designing and implementing the application interface.

### Stage 1 – UI Development
- Build the main application window.
- Build the login screen.
- Build the sidebar and navigation.
- Build dashboards and management screens.
- Build tables, forms, dialogs, buttons, and search components.
- Use mock data to demonstrate the interface.
- Implement screen navigation.
- Ensure consistent design across all modules.

Do not implement SQL queries, database connectivity, or complex business logic during this stage.

### Stage 2 – Business Logic
- Implement input validation.
- Implement authentication and role-based permissions.
- Implement CRUD operations.
- Implement business rules and workflows.
- Connect Controllers to Services.

### Stage 3 – Database Integration
- Create the SQL Server database.
- Implement DAO / Repository classes using JDBC.
- Connect the application to the local database.
- Replace mock data with actual database operations.

### Stage 4 – Testing
- Test all modules.
- Test database operations.
- Test role permissions.
- Test integrated workflows.
- Fix errors and improve usability.

## 3. Database Design Decisions

The following decisions must be followed when implementing the database.

### 3.1. Medicine and Dietary Supplement

Medicine and Dietary Supplement are two separate entities.

- Do not use inheritance between Medicine and Dietary Supplement.
- Maintain separate `Medicine` and `DietarySupplement` tables.
- Both entities can have their own product information and category relationships.

### 3.2. Category

Use a shared Category table.

Suggested attributes:
- category_id (PK)
- category_name
- product_type
- description
- created_at
- updated_at

`product_type` identifies the category type:
- `Medicine`
- `DietarySupplement`

A medicine must reference a Medicine category. A dietary supplement must reference a Dietary Supplement category.

### 3.3. Supplier Relationships

A medicine can be supplied by multiple suppliers.

- Do not store a single supplier_id directly in the Medicine table.
- A supplier can supply multiple medicines.
- The relationship between suppliers and medicines can be determined from `ImportReceipt` and `ImportDetail` records.
- Supplier statistics should be calculated from actual import records.

### 3.4. Work Schedule and Attendance

Use `WorkShift` for shift definitions and `WorkSchedule` for employee shift assignments, scheduled work dates, and actual check-in/check-out/attendance records.

Entities in `database/db.sql`:
- `WorkShift`: Stores shift definitions (`shift_name`, `start_time`, `end_time`).
- `WorkSchedule`: Stores employee shift assignments, scheduled work dates, and actual `check_in_time`, `check_out_time`, and `attendance_status`.

This structure allows the system to compare scheduled working hours with actual attendance.

### 3.5. Promotions

Each invoice can apply a maximum of one promotion.

The Invoice table can reference Promotion through promotion_id.

### 3.6. Model vs. Entity Convention

- **Entity (`com.pharmio.model.entity`):** Plain Java objects (POJOs) mapped 1-to-1 with SQL Server tables and column types (`int`, `BigDecimal`, `LocalDateTime`, `boolean`). Used by the DAO and Service layers for database operations.
- **UI ViewModel (`com.pharmio.model`):** JavaFX property-based models (`StringProperty`, `DoubleProperty`, etc.) used for `TableView` binding and UI display, which may combine fields from multiple tables (e.g., `UserAccount` combining `Account` and `Staff`).

## 4. User Roles

### Admin
- Manage user accounts.
- Create employee accounts.
- Assign roles and permissions.
- Reset passwords.
- Activate or deactivate accounts.
- Manage employee information.

### Pharmacist
- View and manage medicine information according to permissions.
- Manage medicine prices.
- Search and view products.
- Check product information and availability.
- Verify prescriptions when required.
- Process sales and returns.

### Warehouse Staff
- Manage suppliers.
- Manage product imports.
- Monitor inventory and product batches.
- Perform stocktaking.
- Monitor expiration dates and low-stock alerts.

### Manager
- View business dashboards.
- Review sales and business reports.
- Monitor product and inventory statistics.
- Manage promotional campaigns.
- Monitor employee schedules and attendance.

## 5. Priority Modules – UI Development

Build the following modules in this order.

### 5.1. Authentication and User Account Management

Screens:
- Login Screen
- User Account List
- Create Account Form
- Update Account Form
- Reset Password Dialog
- Role and Permission Management

UI requirements:
- Username and password inputs.
- Show/Hide Password.
- Login button.
- Account search and status filters.
- Account table.
- Create, Update, Reset Password, Activate/Deactivate actions.

### 5.2. Medicine Management

Screens:
- Medicine List
- Create Medicine Form
- Update Medicine Form
- Medicine Details
- Medicine Price Management

Suggested displayed information:
- Medicine ID
- Medicine Code
- Medicine Name
- Category
- Brand
- Active Ingredients
- Unit
- Import Price
- Selling Price
- Minimum Stock Level
- Description
- Prescription Requirement
- Status

UI requirements:
- Search by medicine name or code.
- Filter by category and status.
- Display medicine information in TableView.
- Provide Create, View, Update, and Deactivate actions.
- Provide a clear interface for managing selling prices.

### 5.3. Medicine Category Management

Screens:
- Category List
- Create Category Form
- Update Category Form
- Category Details

Suggested information:
- Category ID
- Category Name
- Product Type
- Description
- Created Date

UI requirements:
- Search categories.
- Filter by Product Type.
- Create, Update, View, and Delete actions.
- Prevent deletion when a category is associated with existing products.

### 5.4. Supplier Management

Screens:
- Supplier List
- Create Supplier Form
- Update Supplier Form
- Supplier Details

Suggested information:
- Supplier ID
- Supplier Name
- Contact Person
- Phone Number
- Email
- Address
- Status

UI requirements:
- Search suppliers.
- Filter by status.
- Create, Update, View, and Deactivate actions.
- Display products supplied by each supplier based on import history.

### 5.5. Customer Information Management

Screens:
- Customer List
- Create Customer Form
- Update Customer Form
- Customer Details
- Customer Purchase History

Suggested information:
- Customer ID
- Full Name
- Gender
- Date of Birth
- Phone Number
- Email
- Address
- Created Date

UI requirements:
- Search customers by name or phone number.
- View customer information.
- Create and update customer records.
- Display purchase history when available.

### 5.6. Dashboard and Reports

Create a dashboard with summary cards, charts, and data tables.

Suggested dashboard metrics:
- Total Medicines
- Total Dietary Supplements
- Total Suppliers
- Total Customers
- Total User Accounts
- Active and Inactive Products

Reports must support relevant filters, especially date ranges and product categories.

## 6. Reporting and Statistics Criteria

Implement the following reporting criteria for the priority modules.

### 6.1. User Account Statistics
- Total user accounts.
- Number of active and inactive accounts.
- Number of accounts by role.

### 6.2. Medicine Statistics
- Total number of medicines.
- Number of active and inactive medicines.
- Number of medicines by category.
- Selling price overview.

### 6.3. Category Statistics
- Total number of categories.
- Number of medicine categories.
- Number of dietary supplement categories.
- Number of products in each category.

### 6.4. Supplier Statistics
- Total number of suppliers.
- Number of products supplied by each supplier.
- Supplier import history, when import data is available.

### 6.5. Customer Statistics
- Total number of customers.
- Number of new customers within a selected period.
- Customer registration trends by day, month, or year.

### 6.6. Dashboard Reports

Recommended visualizations:
- Summary cards for key totals.
- Bar chart showing the number of products by category.
- Bar chart showing products supplied by each supplier.
- Line chart showing new customer registrations over time.
- Pie chart showing account status or role distribution.

**Reporting rule:** Do not display fabricated statistics. During UI development, use clearly identified sample data. After database integration, calculate all statistics from actual database records.

Sales revenue, profit, best-selling products, and inventory turnover reports should be implemented in later stages because they depend on sales and inventory transaction data.

## 7. UI Design Standard

### 7.1. Design Direction & Branding
- **Theme:** Modern Enterprise Desktop UI – Clean, Minimalist, Professional, White & Blue.
- **Brand Identity:**
  - **Brand Name:** `PHARMIO`
  - **Tagline:** `Better Health. Brighter Life.`
  - **Primary Brand Color:** `#2563EB` (Blue)
  - **Logo Placement:** Use `/images/pharmio-logo.png` consistently on the Login Screen, Sidebar branding header, and `Stage` window icon. Do not recreate or replace the logo unnecessarily.

### 7.2. Design Tokens

#### Color Palette
| Token | Value | Usage |
|---|---|---|
| Primary | `#2563EB` | Primary buttons, active nav icon/text, key highlights |
| Primary Hover | `#1D4ED8` | Hover state for primary buttons |
| Primary Light | `#DBEAFE` | Active sidebar item background, role badges, icon containers |
| App Background | `#F8FAFC` | Main window and content area background |
| Surface | `#FFFFFF` | Cards, panels, sidebar, topbar, table background |
| Main Text | `#1E293B` | Headings, primary labels, table cell text |
| Secondary Text | `#64748B` | Subtitles, captions, placeholders, metadata |
| Border | `#E2E8F0` | Subtle dividers, card borders, table gridlines |
| Success | `#22A06B` | Active status badges, positive indicators |
| Warning | `#F59E0B` | Near-expiry or caution indicators |
| Error | `#EF4444` | Inactive/error status badges, destructive actions, validation errors |

#### Typography
- **Font Family:** `Segoe UI`
- **Page Title:** 22–24px, Bold (`#1E293B`)
- **Section Title:** 16–18px, Semibold (`#1E293B`)
- **Body Text:** 14px, Regular (`#1E293B`)
- **Table Text:** 13–14px, Regular
- **Caption / Helper Text:** 12–13px, Regular (`#64748B`)

#### Spacing, Radius, Shadows & Icons
- **Spacing Scale:** Use 4px or 8px increments (e.g., `8px`, `12px`, `16px`, `20px`, `24px`, `28px`) for consistent margins, padding, and gaps.
- **Corner Radius:** Inputs `8px`, Buttons `8px`, Cards & Panels `10–12px`, Dialogs `12px`.
- **Shadows:** Subtle elevation only (`dropshadow(gaussian, rgba(15, 23, 42, 0.05), 10, 0, 0, 2)`); avoid heavy shadows, gradients, or glassmorphism.
- **Icons:** Use **Lucide Icons** (`com.pharmio.util.LucideIcon`) exclusively in consistent outline style. Sidebar icons: `18–22px`; feature/dashboard card icons: `24–28px`.

### 7.3. Application Layout
- **Sidebar Navigation:** Compact left panel (`240px` width) with Pharmio logo + tagline at top, clear `Separator`, navigation items with Lucide outline icons (`20px`), distinct active (`#DBEAFE` background, `#2563EB` text/icon) and inactive (`#475569`) states, subtle hover effects, and application version footer.
- **Top Navigation Bar:** Fixed height (`68px`) with page title, optional short page subtitle, notification area when relevant, logged-in user name, role badge, and consistent `Logout` button.
- **Main Content Area:** `#F8FAFC` background with `24–28px` padding, organized into a compact filter/action toolbar card and a primary data card/grid that resizes cleanly with the desktop window.

### 7.4. Core Components & Interaction States
- **Data Tables (`TableView`):** Clean column headers, appropriate column widths, consistent row heights, subtle row separators, clear selected-row highlight (`#DBEAFE`), status/role badges, pagination controls where appropriate, and informative empty states.
- **Buttons & Actions:**
  - **Primary (`btn-primary`):** Create, Save, Confirm (`#2563EB`, hover `#1D4ED8`).
  - **Secondary (`btn-secondary`):** Update, View Details, Cancel (`#FFFFFF` with `#CBD5E1` border).
  - **Danger (`btn-danger-outline`):** Delete, Deactivate, Logout (`#EF4444` text with `#FECACA` border).
  - **Text/Icon (`btn-icon`):** Compact contextual row actions.
  - All buttons must define consistent height, padding, `8px` radius, and hover/pressed/disabled states.
- **Search & Filtering:** Compact horizontal toolbar combining search `TextField`, `ComboBox` filters, `DatePicker` range filters, and a clear-filter action when active.
- **Forms & Dialogs:** `Dialog` modals with `12px` radius, consistent label/input heights, required-field indicators (`*`), logical field grouping, inline validation messages (`#EF4444`), and consistent `Save` / `Cancel` or confirmation buttons.

### 7.5. Module Consistency & JavaFX Guidelines
- Apply this design system uniformly across all existing modules (Login, Dashboard & Reports, User Accounts, Medicines, Categories, Suppliers, Customers) and all planned modules (Dietary Supplements, Employees, Inventory, Imports, Sales, Returns, Work Schedule & Attendance, Promotions).
- Implement layouts using **JavaFX FXML** and **JavaFX CSS** (`theme.css`), using `TableView`, `TextField`, `ComboBox`, `DatePicker`, `Dialog`, and `LucideIcon`.
- Preserve the Three-Layer Architecture (`Controller` – `Service` – `DAO`), `com.pharmio.model.entity`, and `com.pharmio.model` ViewModels.

## 8. Coding Agent Instructions

During the first stage, focus only on the UI.

1. Inspect the existing project structure before making changes.
2. Use JavaFX for all application screens.
3. Build reusable components.
4. Use mock data for tables, cards, and charts.
5. Implement navigation between screens.
6. Follow the specified color scheme and typography.
7. Do not create unnecessary features outside the specified scope.
8. Do not connect to SQL Server during the UI-only stage.
9. Keep Controllers, Services, and DAO layers separated so backend integration can be added later.
10. Make the interface functional for navigation and demonstration, even when using mock data.

After completing each module:
- List the files created or modified.
- Explain the implemented screens.
- Provide instructions to run the application.
- Identify unfinished UI elements.
- Wait for approval before moving to a substantially different module.

## 9. First Implementation Task

Start with the following screens:

1. Login Screen.
2. Main Dashboard.
3. Main Application Layout (Sidebar and Top Bar).
4. User Account Management.
5. Medicine Management.
6. Medicine Category Management.
7. Supplier Management.
8. Customer Information Management.
9. Dashboard and Reports.

Implement the UI using mock data first. Do not implement backend logic or database connectivity until the UI has been reviewed and approved.