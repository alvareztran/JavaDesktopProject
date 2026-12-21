# PHARMIO — Project Knowledge Base for AI Agents

> **Purpose:** A concise business and technical knowledge base describing Pharmio's business domain, features, rules, workflows, and system structure. It is intended to help AI agents, developers, and business analysts understand the project and provide consistent support.
>
> **Source:** Consolidated from `Full Document.docx.md`, including the Problem Definition, CRS, Use Cases UC01–UC16, Acceptance Criteria, Database Design, Process Design, and Coding Standards. This document reflects the source material. Unclear or conflicting requirements are explicitly listed under **Open Questions / BA Notes** and must not be treated as confirmed assumptions.

---

## 1. Project Overview

| Attribute | Description |
|---|---|
| Project | PHARMIO — Medical Store Billing System / Pharmacy Management System |
| Business | B2C retail pharmacy selling medicines and healthcare products |
| Location / Operating model | Can Tho, Vietnam; one business location and one centralized warehouse |
| Product | Desktop application |
| Primary objective | Digitize and centralize pharmacy operations |
| Main users | Admin, Pharmacist, Warehouse Staff, Manager |
| Database / technology stack | SQL Server, Java, JavaFX, JDBC, Apache POI, Maven |
| Client OS | Windows 10/11 |
| Reference client hardware | Intel Core i3 or equivalent, 8 GB RAM, SSD 256 GB or higher |

### 1.1 Business Context and Problems

According to the source document, the pharmacy currently relies on Excel, notebooks, and manual records. Information about medicines, suppliers, customers, inventory, employees, work schedules, and revenue is fragmented.

Key problems to address:

- Fragmented data makes searching, updating, and reconciliation slow, and increases the risk of incorrect, duplicated, or lost records.
- Inventory tracking by **batch/lot**, expiration date, stock movement, and stocktake results is difficult.
- Low-stock, out-of-stock, near-expiry, and expired products are difficult to identify in time.
- Sales, medicine lookup, payment, invoice issuance, and sales-history lookup are still largely manual.
- Employee scheduling, attendance tracking, and HR reporting take too much time.
- The lack of centralized reports makes it difficult for managers to monitor revenue, inventory, and business performance.

### 1.2 Project Goals

- Centralize operational data and internal workflows.
- Reduce manual work and human error.
- Manage inventory by batch and expiration date.
- Support POS sales, prescription checks, and product returns.
- Manage employees, work shifts, and attendance.
- Provide reports for management and decision-making.

### 1.3 Scope and Boundaries

**In scope according to the source document:**

- Authentication and role-based authorization.
- Management of user accounts, employees, suppliers, categories, medicines, dietary supplements, and customers.
- Batch-based goods receiving, Excel import, inventory and expiration tracking, and alerts.
- Stocktaking and inventory adjustment.
- POS, prescriptions, payments, invoices, sales history, and returns.
- Invoice-level promotions.
- Work schedules, attendance, and reporting.
- Revenue, transaction, inventory, import, supplier, category, customer, and HR reports.

**Operating model:** The documented operating model covers one store and one centralized warehouse. Multi-branch operations are not described.

---

## 2. Actors, Roles, and Permissions

| Actor | Main business responsibilities | Use cases |
|---|---|---|
| **Admin** | Manage user accounts, employees, suppliers, medicine categories, medicines, customers, and dietary supplements | UC01–UC08, UC16 |
| **Pharmacist** | Advise on/check medicines, validate prescriptions and medicine safety, process sales and payments, issue invoices, handle returns, and view sales history | UC01, UC09, UC10, UC16 |
| **Warehouse Staff** | Receive goods by batch, import Excel files, monitor stock and expiration dates, perform stocktakes and adjustments, and view inventory reports | UC01, UC11, UC12, UC16 |
| **Manager** | Manage work schedules, view revenue by shift, manage attendance, manage promotions, and supervise operations | UC01, UC13–UC16 |

**Access control principle:** Users sign in with a username and password. Available screens and functions depend on the user's role and permissions. The source document describes Role-Based Access Control (RBAC).

> **BA note:** The Actor Description assigns UC03 to Admin, while another part of the UC03 description identifies Manager. The Project Understanding section says Admin manages employees. The final role authorized to perform UC03 must be confirmed.

---

## 3. Functional Map — 16 Use Cases

| UC | Module | Actor in Actor Description | Summary |
|---|---|---|---|
| UC01 | Login | All roles | Authenticate the user and load permissions based on role |
| UC02 | User Accounts | Admin | CRUD accounts, reset passwords, activate/deactivate accounts |
| UC03 | Employees | Admin* | Create, update, view employee profiles, and manage employee status |
| UC04 | Suppliers | Admin | CRUD suppliers and view supplier statistics |
| UC05 | Medicine Categories | Admin | CRUD categories and view medicine counts by category |
| UC06 | Medicines | Admin | CRUD medicine information, pricing, status, and safety information |
| UC07 | Customers | Admin | CRUD customer records and view new-customer statistics |
| UC08 | Dietary Supplements | Admin | Manage dietary-supplement-specific information |
| UC09 | POS / Sales | Pharmacist | Search medicines/batches, manage cart, perform Rx safety checks, apply promotions, accept payment, issue invoices, and view reports |
| UC10 | Returns | Pharmacist | Find the original invoice, validate return eligibility, issue refunds, and restock eligible items |
| UC11 | Batch Import & Inventory | Warehouse Staff | Receive goods by batch, import Excel data, update stock, generate alerts, and view reports |
| UC12 | Stocktaking | Warehouse Staff | Count stock, calculate discrepancies, record reasons/evidence, and reconcile inventory |
| UC13 | Work Schedules | Manager | View, create, update, and cancel schedules; view revenue by shift |
| UC14 | Attendance | Manager | View/review attendance records and generate monthly reports |
| UC15 | Promotions | Manager | CRUD and activate/deactivate promotion campaigns |
| UC16 | Logout | All roles | End the session and return to the Login screen |

\* The role responsible for UC03 requires confirmation, as noted above.

---

## 4. Detailed Business Processes and Rules

### 4.1 Authentication and Account Administration (UC01–UC02)

**Login**
- Inputs: username and password.
- On success, the system authenticates the user, loads permissions according to the user's role, and displays the appropriate interface.
- Logout (UC16) terminates the session and returns the user to Login. The user must sign in again to continue.

**Manage User Accounts**
- Admin can view the account list and search/filter by status and role.
- Account creation fields: username, password, confirm password, employee information, and role.
- Admin can update account information and role. If the role changes, permissions must reflect the new role.
- Admin can reset passwords.
- Admin can activate/deactivate accounts.
- An Inactive account must not be allowed to log in.

### 4.2 Master Data Management (UC03–UC08)

**Employees (UC03)**
- Data fields: Staff Code (may be auto-generated, e.g. `NV001`), Full Name, Gender (optional), DOB (optional), Phone, Email (optional), Address (optional), Job Title, Date Hired, and Employment Status.
- Employment Status is described as Active/Resigned. One section represents this as `1 = Active`, `0 = Resigned`.
- Users can view full employee profiles, update information, and change employment status.

**Suppliers (UC04)**
- Data fields: Supplier ID, Supplier Name, Contact Person, Phone, Email, Address, and Description.
- Supports search and statistics such as total suppliers and number of products supplied by each supplier.
- A supplier linked to an import receipt must not be deleted.

**Medicine Categories (UC05)**
- Data fields: Category ID, Category Name, and Description.
- Supports search and statistics such as total categories and medicine count per category.
- A category currently used by a medicine must not be deleted.

**Medicines (UC06)**
- Functional data fields: Category, Medicine Name, Brand, Ingredients, Unit, Selling Price, Description, Prescription Required, Contraindications, Drug Interactions, and Status.
- The list supports searching/filtering by category and status.
- Status values: Active/Inactive.
- A medicine linked to transactions or inventory/batch/import/invoice records must not be deleted.

**Customers (UC07)**
- Data fields: Customer Name, Gender, DOB, Phone, Email (optional), and Address (optional).
- Supports searching by name/phone number and reporting new customers over a selected period.
- A customer with related invoices/transactions must not be deleted.
- The database design also includes `allergies` and `medical_history` to support medicine-safety checks.

**Dietary Supplements (UC08)**
- According to UC08, a dietary supplement contains specialized information linked to a base product in `Medicine`, with a 1-to-1 relationship through `medicine_id`.
- Specialized fields: Health Benefits, Target Users, Recommended Dosage, and Usage Warnings.
- According to the use case, the selling price is updated on the base `Medicine` record.
- The database design includes approval statuses `Pending`, `Approved`, and `Rejected`. The POS description indicates that only eligible/approved products may be sold.
- A supplement linked to an invoice or batch inventory record must not be deleted.

### 4.3 POS / Sales (UC09)

**End-to-end workflow**
1. The Pharmacist searches for a medicine/dietary supplement by code or name and may filter by category.
2. The system displays Active products and their selling prices.
3. The system finds eligible batches and prioritizes them using **FEFO (First Expired, First Out)**.
4. The Pharmacist selects a customer (optional; walk-in sales are supported).
5. For prescription medicines, the Pharmacist records the prescription and performs a safety check.
6. The Pharmacist adds products/batches to the cart, changes quantities, or removes items.
7. The Pharmacist validates and applies a promotion code if eligible.
8. The Pharmacist confirms payment.
9. The system saves the invoice and invoice details, deducts batch stock, and generates an invoice that can be printed/exported.
10. The Pharmacist can search sales history and view revenue reports.

**FEFO and batch eligibility**
- A batch is eligible for sale when `expiry_date > today` and `quantity_in_stock > 0`.
- The batch with the nearest expiration date is prioritized.
- Cart quantity must not exceed the available stock of the selected batch.

**Prescription and medicine safety**
- Applies to prescription-only medicines (Rx).
- Possible inputs include Customer ID/Phone, Medicine IDs, prescription flag, doctor name, clinic name, diagnosis, prescription image URL, and the `safety_checked` confirmation.
- The system checks allergies, medical history, contraindications, and drug interactions.
- The system displays warnings when conflicts are detected.
- Prescription information and the Pharmacist's safety-check confirmation are stored with the invoice/prescription relationship.

**Promotion application**
- A promotion must be Active, within its validity period, and meet `min_invoice_amount`.
- A percentage discount must not exceed `max_discount_amount` when a cap is configured.
- If a promotion is invalid, expired, or does not meet its conditions, the system displays an error and does not change the total amount.

**Invoice and payment**
- Each invoice has a unique `invoice_code`.
- On completion: `payment_status = Paid` and `status = Completed`.
- The system saves `Invoice` and `Invoice_Detail` records and deducts stock from `Batch`.
- `unit_price` in invoice details is the price at the time the invoice is issued (a price snapshot).
- Payment methods listed in the database design: Cash, QRTransfer, and Card. `transaction_code` may store a QR/POS transaction reference.
- `total_amount` is the amount payable by the customer after discounts. The documented line-total formula is `quantity * unit_price - discount_amount`.

**Sales history and reports**
- Search by Invoice Code or Customer Phone; filter by date range, payment method, and product type.
- Metrics mentioned: gross revenue, discounts, net revenue, total invoices, and Rx vs OTC breakdown.

### 4.4 Returns and Refunds (UC10)

**Workflow**
1. Find the original invoice using invoice code or customer phone.
2. Display purchase date, payment method, line items, batch, and unit price.
3. Verify that the invoice is Completed/Paid and that the requested return quantity does not exceed the remaining returnable quantity.
4. Record a return receipt and its return details, reason, item condition, and refund method.
5. Update invoice status to `PartiallyReturned` or `FullyReturned`.
6. Add returned quantity back to the original batch only when item condition is `Restock`.

**Rules**
- A return must not exceed the remaining returnable quantity.
- Invalid invoices and invoices already marked `FullyReturned` must be blocked.
- `Restock`: add the returned quantity back to the original batch.
- `Dispose`: do not add the quantity back to sellable stock.
- Refund unit price is taken from the original invoice.
- Refund methods listed: Cash or BankTransfer.
- Return History supports searching by return code, invoice code, and date range.

### 4.5 Batch Import and Inventory (UC11)

**Create Import Receipt**
- Select Supplier, Staff, Import Date, Import Source (`ManualEntry` or `ExcelImport`), and Notes.
- Each line contains product (Medicine/Supplement), Batch Number, Manufacturing Date, Expiry Date, Quantity Imported, and Unit Price.
- Generate `import_code`, calculate `total_amount`, save Import Receipt and Import Detail records, and update Batch inventory.

**Validation**
- Supplier must exist and be Active (`status = 1`).
- `mfg_date < expiry_date`.
- `expiry_date > today`.
- `quantity_imported > 0`.
- `unit_price > 0`.
- Missing or invalid data must block saving and display an error.

**Batch update**
- If the corresponding batch already exists, add `quantity_imported` to `quantity_in_stock`.
- Otherwise, create a new batch.
- Batch statuses: `Valid`, `NearExpiry`, `Expired`, `OutOfStock`.
- Updated stock must be reflected immediately in POS and inventory lookup.

**Excel import**
- Apache POI reads the Excel file.
- Validate each row: product identifier, batch number, manufacturing date, expiry date, quantity, and unit price.
- If errors exist, highlight the invalid rows and provide detailed error messages.
- Valid data is populated into the form for user review before it is officially saved.

**Alerts and inventory reports**
- Monitor Low-stock, Out-of-stock, NearExpiry, and Expired conditions.
- Low-stock applies when total valid stock is less than or equal to `min_stock_level`; OutOfStock applies when stock equals zero.
- Near-expiry is based on a configurable threshold; the source document does not specify the number of days.
- Reports:
  - **Import & Inventory:** imported quantities, import values, and current stock.
  - **Batch & Expiration:** stock by batch, expiry date, and batch status.
  - **Restocking:** low/out-of-stock items, minimum stock, current stock, and preferred supplier.
- Filters include date range, category, and supplier.

### 4.6 Stocktaking (UC12)

**Workflow**
1. Warehouse Staff creates a stocktake session, selects a batch, and enters the physical quantity.
2. The system retrieves `system_qty` from `Batch`.
3. Calculate `discrepancy_qty = physical_qty - system_qty`.
4. If the discrepancy is not zero, record an adjustment reason and evidence image.
5. Confirm reconciliation to update the Batch quantity to the physical quantity.
6. Change stocktake status from `InProgress` to `Reconciled`.
7. View stocktake history/reports.

**Rules**
- `physical_qty` must be a non-negative integer.
- `discrepancy_qty = 0`: matched; below zero: shortage; above zero: surplus.
- When discrepancy is not zero, the reason must be one of `Damaged`, `Expired`, `Loss`, or `CountError`.
- The image URL is described as optional/recommended in one section, but another input description says it is required through an extension. This must be confirmed.
- Reconciliation sets `Batch.quantity_in_stock = physical_qty` and updates batch status (for example, zero stock results in `OutOfStock`).
- A stocktake session already marked `Reconciled` must not be reconciled again.
- Database stocktake statuses: `InProgress`, `Reconciled`, `Cancelled`.

### 4.7 Work Schedules (UC13)

- Manager views schedules by day/week/month and filters by employee, date range, and shift.
- A schedule contains employee, work date, shift, start time, end time, and notes.
- When updating a schedule, the system checks employee availability and prevents overlapping schedules.
- Schedule cancellation is supported; a cancellation reason is recorded and the schedule is removed from active assignments.
- The module supports viewing revenue statistics by work shift.
- **BA note:** The section titled "Create Work Schedule" describes viewing schedules rather than creating them. The required creation fields and creation rules must be confirmed.

### 4.8 Attendance (UC14)

- Manager views records by employee, date, and status.
- Data includes attendance date, check-in, check-out, working hours, and attendance status.
- Attendance review allows review notes/status to be added while preserving the original check-in/check-out timestamps.
- Reports by month/year/date range show total working days/hours, check-in/out, lateness, and absences.
- Database statuses: `OnTime`, `Late`, `EarlyLeave`, `Absent` (may be nullable).

### 4.9 Promotions (UC15)

**Campaign fields**
- `promotion_code` (unique), `program_name`, and description.
- `discount_type`: `Percentage` or `FixedAmount`.
- `discount_value`.
- `max_discount_amount` (applies to Percentage).
- `min_invoice_amount`.
- `start_date`, `end_date`.
- `status`: Active/Inactive.

**Validation**
- Promotion code must be unique.
- `start_date < end_date`.
- `discount_value > 0`.
- For Percentage: `discount_value <= 100`.
- `min_invoice_amount >= 0`.
- For Percentage, if a cap is entered: `max_discount_amount > 0`.
- For FixedAmount, the maximum discount cap does not apply and should be null.
- Deactivated promotion codes must be rejected by POS.
- A promotion referenced by an Invoice must not be deleted; deactivation is recommended instead.

---

## 5. Core Business Rules — Quick Reference

| ID | Rule |
|---|---|
| BR-01 | Every user must log in; permissions depend on the user's role. |
| BR-02 | An Inactive account cannot log in. |
| BR-03 | Master data referenced by transactions/inventory must not be deleted (supplier, category, medicine, customer, supplement, promotion). |
| BR-04 | Only Active medicines/products and eligible/approved supplements may appear in the sales list. |
| BR-05 | A saleable batch must not be expired (`expiry_date > today`) and must have available stock (`quantity_in_stock > 0`). |
| BR-06 | POS prioritizes batches using FEFO. |
| BR-07 | Cart quantity must not exceed the selected batch's available stock. |
| BR-08 | Rx sales require prescription safety checks covering allergies, medical history, contraindications, and drug interactions. |
| BR-09 | A promotion must be Active, within its validity period, and meet the minimum invoice amount; percentage discounts may be limited by a maximum discount cap. |
| BR-10 | Completing a sale must save the invoice/details and deduct batch stock consistently. |
| BR-11 | A return is allowed only for a valid invoice; returned quantity must not exceed the remaining returnable quantity. |
| BR-12 | Returned items are added back to stock only when condition is `Restock`; `Dispose` items are excluded from sellable stock. |
| BR-13 | An import is valid only when the supplier is Active, manufacturing date is before expiry date, expiry date is in the future, and quantity/unit price are greater than zero. |
| BR-14 | Importing an existing batch increases its stock; a new batch creates a new record. |
| BR-15 | Low-stock is based on total valid stock less than or equal to `min_stock_level`; out-of-stock applies at zero. |
| BR-16 | Stocktake variance = physical quantity - system quantity. |
| BR-17 | Reconciliation updates batch stock to the physical quantity; an already Reconciled session cannot be reconciled again. |
| BR-18 | Employee schedules must not overlap; availability must be checked when schedules are updated. |
| BR-19 | Attendance review must not modify the original check-in/check-out timestamps. |
| BR-20 | A promotion used by an invoice must not be deleted; deactivation is the alternative. |

---

## 6. Data Model / Database Concepts

The Project Review document states that the design contains **19 tables**. The entities and structures below summarize tables/fields clearly referenced in the Data Dictionary and use cases. Do not infer additional fields that are not supported by the source.

### 6.1 Main Entities and Responsibilities

| Entity / Table | Purpose and key relationships |
|---|---|
| `Staff` | Employee profile; referenced by accounts, imports, stocktakes, invoices, returns, schedules, and attendance |
| `UserAccount` | Login information, role, account status, and Staff relationship |
| `Supplier` | Supplier master data; linked to ImportReceipt |
| `Category` | Product category; linked to Medicine and/or DietarySupplement |
| `Medicine` | Medicine/product master data: category, supplier, price, prescription flag, contraindications/interactions, minimum stock, and status |
| `DietarySupplement` | Supplement-specific information and approval status; UC08 describes a 1-to-1 link to a base product |
| `Customer` | Customer profile; includes allergies and medical_history for safety screening |
| `Batch` | Batch-level inventory, product reference, batch number, manufacturing/expiry dates, quantity, and status |
| `ImportReceipt` | Import receipt header: supplier, staff, import code/date/source/total/status |
| `ImportDetail` | Imported product line: batch, quantity, unit price, and line total |
| `Stocktake` | Stocktake session header: staff, code, date, status, and notes |
| `StocktakeDetail` | Batch-level stocktake line: system/physical/discrepancy quantity, reason, and image |
| `WorkSchedule` | Employee work schedule/shift; Invoice references it through `schedule_id` |
| `Attendance` | Attendance information, check-in/out, status, and notes |
| `Promotion` | Invoice-level campaign, discount rules, validity period, and status |
| `Prescription` | Prescription information: doctor, clinic, diagnosis, date, image, and customer |
| `PrescriptionDetail` | Prescribed medicines, quantity, dosage, usage instructions, and duration |
| `Invoice` | Sales invoice header: customer/staff/schedule/promotion/payment/status |
| `InvoiceDetail` | Sales line: batch, prescription detail, quantity, unit price, discount, and line total |
| `InvoicePrescription` | Junction table linking Invoice and Prescription |
| `ReturnReceipt` | Return/refund header: invoice, staff, reason, amount, and method |
| `ReturnDetail` | Returned line: invoice detail, quantity, refund unit price, and item condition |

> **Important discrepancy:** Project Review states "19-table ERD", but the entities mentioned in the Data Dictionary/use cases may exceed 19 when all referenced tables are counted (for example, `InvoicePrescription`, `PrescriptionDetail`, and `ReturnDetail`). Verify the actual ERD/SQL script before treating the table count as final.

### 6.2 Important Relationships

- Supplier 1 — N ImportReceipt.
- Staff 1 — N ImportReceipt / Stocktake / Invoice / ReturnReceipt.
- ImportReceipt 1 — N ImportDetail.
- ImportDetail references Batch.
- Medicine/Supplement has multiple Batches in the inventory design.
- Stocktake 1 — N StocktakeDetail; StocktakeDetail references Batch.
- Customer 1 — N Invoice (`customer_id` may be null for walk-in sales).
- Invoice 1 — N InvoiceDetail.
- InvoiceDetail references Batch and may reference PrescriptionDetail.
- Invoice may reference Promotion and WorkSchedule.
- Invoice N — N Prescription through InvoicePrescription.
- Prescription 1 — N PrescriptionDetail.
- Invoice 1 — N ReturnReceipt; ReturnReceipt 1 — N ReturnDetail.
- ReturnDetail references InvoiceDetail to identify the returnable quantity and original price.

### 6.3 Key Fields and Enums

| Domain | Fields / values |
|---|---|
| Batch | `batch_number`, `mfg_date`, `expiry_date`, `quantity_in_stock`, `batch_status` |
| Batch status | `Valid`, `NearExpiry`, `Expired`, `OutOfStock` |
| Import source | `ManualEntry`, `ExcelImport` |
| Stocktake status | `InProgress`, `Reconciled`, `Cancelled` |
| Adjustment reason | `Damaged`, `Expired`, `Loss`, `CountError` |
| Invoice payment status | `Paid`, `Unpaid` |
| Invoice status | `Completed`, `PartiallyReturned`, `FullyReturned` |
| Payment method | `Cash`, `QRTransfer`, `Card` |
| Return condition | `Restock`, `Dispose` |
| Refund method | `Cash`, `BankTransfer` |
| Promotion discount type | `Percentage`, `FixedAmount` |
| Attendance status | `OnTime`, `Late`, `EarlyLeave`, `Absent` |
| Supplement approval | `Pending`, `Approved`, `Rejected` |

### 6.4 Data Integrity Expectations

- Primary Key (PK) and Foreign Key (FK) constraints maintain relationships.
- Codes such as `invoice_code`, `import_code`, `return_code`, `stocktake_code`, and `promotion_code` are described as unique.
- Many tables use identity primary keys.
- Multi-table business transactions must remain consistent:
  - Sales: invoice + details + batch stock deduction.
  - Import: import receipt + details + batch update.
  - Return: return receipt + details + conditional restocking.
  - Stocktake: reconciliation + batch update.
- Invoice detail prices must be stored as snapshots at the time of sale and must not change when the master product price is updated later.

---

## 7. Reports and Metrics

| Report / Statistics | Actor | Measures / dimensions |
|---|---|---|
| Sales & Revenue | Pharmacist / Manager | Gross revenue, discounts, net revenue, invoice count, Rx vs OTC |
| Revenue by Shift | Manager | Revenue grouped by work shift |
| Import & Inventory | Warehouse Staff | Imported quantity, import value, current stock |
| Batch & Expiration | Warehouse Staff | Quantity by batch, expiry date, batch status |
| Restocking | Warehouse Staff | Low/out-of-stock items, minimum stock, current stock, preferred supplier |
| Stocktake | Warehouse Staff | System quantity, physical quantity, discrepancy, reason, evidence/history |
| Supplier Statistics | Admin | Total suppliers, products supplied per supplier |
| Category Statistics | Admin | Total categories, medicine count per category |
| Customer Statistics | Admin | New customers in the selected period |
| Attendance | Manager | Working days/hours, check-in/out, lateness/absence by period |

---

## 8. Technical Architecture and Coding Conventions

### 8.1 Technology

- Java desktop application.
- JavaFX for the user interface.
- SQL Server database.
- JDBC for database connectivity.
- Apache POI for Excel import.
- Maven for dependency and build management.
- Client environment: Windows 10/11 + JRE.
- Dedicated server: the source document says one is not required; the database is described as running in the client environment.

### 8.2 Layered Package Structure

| Layer / package | Responsibility |
|---|---|
| `model` / `entity` | POJO/JavaBean classes mapped directly to database tables |
| `dao` | JDBC operations: Connection, PreparedStatement, ResultSet |
| `service` | Business validation, transaction management, and DAO orchestration |
| `controller` | JavaFX event handlers, FXML binding, and delegation to services |
| `util` / `config` | Database connection manager, alert dialogs, date formatters, and shared helpers |

**Expected interaction:** JavaFX Controller → Service → DAO → SQL Server. Entity/Model objects carry data between layers.

### 8.3 Coding Standards

- Package names: lowercase, concise, and hierarchical.
- Class/interface names: PascalCase, nouns, and avoid unnecessary abbreviations.
- Method names: camelCase and verbs.
- Variable names: meaningful camelCase.
- Constants: UPPER_SNAKE_CASE.
- FXML filenames and controller names must correspond; `@FXML` fields use prefixes based on control type.
- Use 4-space indentation; recommended line length is <= 80 characters.
- Add Javadoc for classes, interfaces, constructors, methods, and fields; use `@param`, `@return`, `@author`, and `@version`.
- Use `FIXME` for bugs/broken code and `XXX` for working code that still needs improvement.

---

## 9. Acceptance Criteria — Business-Level Definition of Done

The system is considered to meet the documented business requirements when:

1. Valid users can log in and can access only the functions permitted by their roles.
2. Admin can manage accounts, employees, suppliers, categories, medicines, customers, and supplements.
3. POS can find products and available stock, perform Rx checks when required, manage carts/promotions/payments, and issue invoices.
4. Sales history and transaction information can be searched.
5. Returns validate the invoice and quantity, issue refunds, and update stock according to the return condition.
6. Batch-based receiving records supplier, quantity, purchase price, batch number, manufacturing date, and expiry date; Excel import works.
7. The system monitors batches, stock, expiration dates, and low/out-of-stock/near-expiry alerts.
8. Stocktaking compares system and physical quantities, records discrepancies/reasons, and preserves history.
9. Manager can manage schedules, view revenue by shift, manage attendance, and generate monthly reports.
10. Manager can manage promotions and their application conditions.
11. The system provides revenue, transaction, inventory, supplier/category/customer, and attendance reports.
12. Logout terminates the session and returns the user to Login.

---

## 10. Open Questions / BA Notes

The following points are inconsistent or insufficiently specified in the source. Agents must not silently turn them into confirmed requirements.

1. **UC03 ownership:** Actor Description assigns UC03 to Admin; the UC03 description says Manager; Project Understanding says Admin manages employees. Confirm the authorized role.
2. **Supplement product model:** UC08 describes a supplement as a 1-to-1 record linked to Medicine through `medicine_id`, but the Data Dictionary excerpt describes `DietarySupplement` with its own `supplement_id`, `category_id`, `supplement_code`, `supplement_name`, and `selling_price`. Confirm the actual model and source of selling price.
3. **Table count:** Project Review states 19 tables, while the entities referenced in the Data Dictionary/use cases appear to exceed 19. Verify against the ERD/SQL script.
4. **UC13 schedule creation:** The "Create Work Schedule" section describes viewing schedules. The creation inputs/outputs are unclear. Confirm fields, shift master data, and overlap rules.
5. **Stocktake evidence:** The image URL is described as optional/recommended in one section, but required in another input description when there is a discrepancy. Confirm whether it is mandatory.
6. **Near-expiry threshold:** A configurable near-expiry threshold is mentioned, but the number of days and configuration location are not specified.
7. **Low-stock aggregation:** The rule uses total valid stock compared with `min_stock_level`; confirm whether this is calculated per product, per batch, or per warehouse.
8. **Prescription enforcement:** The document describes safety warnings and `safety_checked`, but does not clarify whether contraindications/interactions hard-block checkout or allow a Pharmacist override with a recorded reason.
9. **Return policy:** The return time limit, packaging condition, refund calculation when the original invoice included a discount, and approval role are not specified.
10. **Payment integration:** Payment methods are listed, but payment-gateway integration/reconciliation versus manual recording is not described.
11. **Promotion scope:** The general scope mentions selecting applicable products, but UC15 describes invoice-level promotions and does not show product-mapping fields. Confirm whether promotions apply to the whole invoice or selected products.
12. **Inventory adjustment governance:** UC12 allows Warehouse Staff to reconcile directly, while the task sheet mentions inventory-adjustment approval. Confirm whether Manager approval is required.
13. **Security/non-functional requirements:** Login/RBAC are mentioned, but password policy, password hashing, session timeout, audit logs, backup/restore, encryption, performance SLA, and concurrency are not specified.
14. **Customer medical data:** `allergies` and `medical_history` support safety screening. Define who may view/edit this data and the applicable sensitive-data protection policy.
15. **Walk-in customers:** `customer_id` is nullable on Invoice, but it is unclear whether a customer profile must be created for walk-in sales.

---

## 11. Guidance for AI Agents

When reading code, analyzing requirements, proposing changes, or answering questions about Pharmio:

1. **Use this file as the project business baseline.** When newer code, SQL, or ERD artifacts are available, compare them with this baseline and explicitly describe any differences.
2. Do not invent features, roles, statuses, fields, validations, or workflows that are not supported by the source.
3. Preserve business terms and enum values used by the source (for example, `FEFO`, `NearExpiry`, `PartiallyReturned`, and `Reconciled`).
4. Clearly distinguish:
   - **Documented requirement:** explicitly stated in the source document.
   - **Inference:** a conclusion used to explain a workflow; it must be labeled as an inference.
   - **Open question:** insufficiently specified and requires clarification from the BA/PO.
5. When changing inventory data, consider impacts across Import, POS, Return, Stocktake, Batch Alerts, and Reports.
6. When updating master prices, do not change price snapshots on already-issued invoices.
7. Multi-table write operations must preserve transaction consistency.
8. Do not delete master records referenced by transactions/batches; prefer setting the record to Inactive when the business rules allow it.
9. For Rx products, do not bypass prescription safety screening or Pharmacist confirmation.
10. For inventory dispatch, apply batch eligibility and FEFO as documented.
11. For promotions, validate status, validity dates, minimum invoice amount, and discount cap at checkout.
12. If a new request conflicts with this document, identify the conflict and ask for clarification. Do not silently choose one interpretation.

---

## 12. Glossary

| Term | Meaning |
|---|---|
| POS | Point of Sale — the in-store checkout/sales process |
| Rx | Prescription-only medicine |
| OTC | Over-the-counter medicine |
| FEFO | First Expired, First Out — dispatch the batch with the nearest expiry date first |
| Batch / Lot | A product lot with its own batch number and expiration date |
| Stocktaking | Physical inventory counting |
| Reconciliation | Reconciling/updating system stock based on physical count results |
| Restock | A returned item that is eligible to be added back to sellable inventory |
| Dispose | A returned item that must not be added back to sellable inventory |
| RBAC | Role-Based Access Control |
| Gross Revenue | Revenue before discounts |
| Net Revenue | Revenue after discounts |
| Min Stock Level | Minimum stock threshold used to trigger replenishment alerts |

---

**End of Pharmio Agent Knowledge Base**
