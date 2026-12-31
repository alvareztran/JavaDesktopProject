CREATE DATABASE PHARMIO;
GO

USE PHARMIO;
GO

CREATE TABLE
    Employees (
        employee_id INT IDENTITY (1, 1) PRIMARY KEY,
        employee_code NVARCHAR (20) NOT NULL UNIQUE,
        full_name NVARCHAR (100) NOT NULL,
        gender NVARCHAR (10) NULL,
        dob DATE NULL,
        phone NVARCHAR (20) NOT NULL,
        email NVARCHAR (100) NULL,
        address NVARCHAR (255) NULL,
        job_title NVARCHAR (50) NOT NULL,
        date_hired DATE NOT NULL,
        status BIT NOT NULL DEFAULT 1,
        CONSTRAINT CK_Employees_Gender CHECK (
            gender IS NULL
            OR gender IN (N'Male', N'Female', N'Other')
        )
    );

CREATE TABLE
    Customer (
        customer_id INT IDENTITY (1, 1) PRIMARY KEY,
        full_name NVARCHAR (100) NOT NULL,
        gender NVARCHAR (10) NULL,
        dob DATE NULL,
        phone NVARCHAR (20) NOT NULL UNIQUE,
        address NVARCHAR (255) NULL,
        allergies NVARCHAR (MAX) NULL,
        medical_history NVARCHAR (MAX) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        CONSTRAINT CK_Customer_Gender CHECK (
            gender IS NULL
            OR gender IN (N'Male', N'Female', N'Other')
        )
    );

CREATE TABLE
    Account (
        account_id INT IDENTITY (1, 1) PRIMARY KEY,
        employee_id INT NOT NULL,
        username NVARCHAR (50) NOT NULL UNIQUE,
        password_hash NVARCHAR (255) NOT NULL,
        role NVARCHAR (30) NOT NULL,
        status BIT NOT NULL DEFAULT 1,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        CONSTRAINT FK_Account_Employees FOREIGN KEY (employee_id) REFERENCES Employees (employee_id),
        CONSTRAINT CK_Account_Role CHECK (
            role IN (
                'Admin',
                'Manager',
                'Pharmacist',
                'WarehouseStaff'
            )
        )
    );

CREATE TABLE
    Category (
        category_id INT IDENTITY (1, 1) PRIMARY KEY,
        category_name NVARCHAR (100) NOT NULL,
        product_type NVARCHAR (30) NOT NULL,
        description NVARCHAR (255) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        updated_at DATETIME2 NULL,
        CONSTRAINT UQ_Category_Name_Type UNIQUE (category_name, product_type),
        CONSTRAINT CK_Category_ProductType CHECK (product_type IN ('Medicine', 'DietarySupplement'))
    );

CREATE TABLE
    Supplier (
        supplier_id INT IDENTITY (1, 1) PRIMARY KEY,
        supplier_name NVARCHAR (150) NOT NULL,
        contact_person NVARCHAR (100) NULL,
        phone NVARCHAR (20) NOT NULL,
        address NVARCHAR (255) NULL,
        email NVARCHAR (100) NULL,
        status BIT NOT NULL DEFAULT 1,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        updated_at DATETIME2 NULL
    );

CREATE TABLE
    WorkShift (
        shift_id INT IDENTITY (1, 1) PRIMARY KEY,
        shift_name NVARCHAR (50) NOT NULL UNIQUE,
        start_time TIME NOT NULL,
        end_time TIME NOT NULL,
        description NVARCHAR (255) NULL,
        CONSTRAINT CK_WorkShift_Time CHECK (end_time > start_time)
    );

CREATE TABLE
    Medicine (
        medicine_id INT IDENTITY (1, 1) PRIMARY KEY,
        category_id INT NOT NULL,
        medicine_code NVARCHAR (30) NOT NULL UNIQUE,
        medicine_name NVARCHAR (150) NOT NULL,
        brand NVARCHAR (100) NULL,
        active_ingredient NVARCHAR (150) NULL,
        unit NVARCHAR (30) NOT NULL,
        selling_price DECIMAL(18, 2) NOT NULL,
        min_stock_level INT NOT NULL DEFAULT 0,
        description NVARCHAR (MAX) NULL,
        prescription_required BIT NOT NULL DEFAULT 0,
        contraindications NVARCHAR (MAX) NULL,
        drug_interactions NVARCHAR (MAX) NULL,
        status BIT NOT NULL DEFAULT 1,
        CONSTRAINT FK_Medicine_Category FOREIGN KEY (category_id) REFERENCES Category (category_id),
        CONSTRAINT CK_Medicine_SellingPrice CHECK (selling_price >= 0),
        CONSTRAINT CK_Medicine_MinStockLevel CHECK (min_stock_level >= 0)
    );

CREATE TABLE
    DietarySupplement (
        supplement_id INT IDENTITY (1, 1) PRIMARY KEY,
        category_id INT NOT NULL,
        supplement_code NVARCHAR (30) NOT NULL UNIQUE,
        supplement_name NVARCHAR (150) NOT NULL,
        brand NVARCHAR (100) NULL,
        unit NVARCHAR (30) NOT NULL,
        selling_price DECIMAL(18, 2) NOT NULL,
        min_stock_level INT NOT NULL DEFAULT 0,
        health_benefits NVARCHAR (MAX) NOT NULL,
        target_users NVARCHAR (150) NOT NULL,
        recommended_dosage NVARCHAR (255) NOT NULL,
        usage_warnings NVARCHAR (MAX) NULL,
        approval_status NVARCHAR (30) NOT NULL DEFAULT 'Pending',
        status BIT NOT NULL DEFAULT 1,
        CONSTRAINT FK_DietarySupplement_Category FOREIGN KEY (category_id) REFERENCES Category (category_id),
        CONSTRAINT CK_DietarySupplement_SellingPrice CHECK (selling_price >= 0),
        CONSTRAINT CK_DietarySupplement_MinStockLevel CHECK (min_stock_level >= 0),
        CONSTRAINT CK_DietarySupplement_ApprovalStatus CHECK (
            approval_status IN ('Pending', 'Approved', 'Rejected')
        )
    );

CREATE TABLE
    Promotion (
        promotion_id INT IDENTITY (1, 1) PRIMARY KEY,
        promotion_code NVARCHAR (30) NOT NULL UNIQUE,
        program_name NVARCHAR (150) NOT NULL,
        description NVARCHAR (255) NULL,
        discount_type NVARCHAR (20) NOT NULL,
        discount_value DECIMAL(18, 2) NOT NULL,
        max_discount_amount DECIMAL(18, 2) NULL,
        min_invoice_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
        start_date DATETIME2 NOT NULL,
        end_date DATETIME2 NOT NULL,
        status BIT NOT NULL DEFAULT 1,
        CONSTRAINT CK_Promotion_DiscountType CHECK (discount_type IN ('Percentage', 'FixedAmount')),
        CONSTRAINT CK_Promotion_DiscountValue CHECK (
            discount_value > 0
            AND (
                discount_type <> 'Percentage'
                OR discount_value <= 100
            )
        ),
        CONSTRAINT CK_Promotion_MaxDiscount CHECK (
            max_discount_amount IS NULL
            OR (
                max_discount_amount > 0
                AND discount_type = 'Percentage'
            )
        ),
        CONSTRAINT CK_Promotion_MinInvoice CHECK (min_invoice_amount >= 0),
        CONSTRAINT CK_Promotion_Date CHECK (end_date > start_date)
    );

CREATE TABLE
    WorkSchedule (
        schedule_id INT IDENTITY (1, 1) PRIMARY KEY,
        employee_id INT NOT NULL,
        shift_id INT NOT NULL,
        work_date DATE NOT NULL,
        schedule_status NVARCHAR (30) NOT NULL DEFAULT 'Planned',
        check_in_time DATETIME2 NULL,
        check_out_time DATETIME2 NULL,
        attendance_status NVARCHAR (30) NULL,
        notes NVARCHAR (255) NULL,
        CONSTRAINT FK_WorkSchedule_Employees FOREIGN KEY (employee_id) REFERENCES Employees (employee_id),
        CONSTRAINT FK_WorkSchedule_WorkShift FOREIGN KEY (shift_id) REFERENCES WorkShift (shift_id),
        CONSTRAINT CK_WorkSchedule_ScheduleStatus CHECK (
            schedule_status IN ('Planned', 'Confirmed', 'Cancelled')
        ),
        CONSTRAINT CK_WorkSchedule_AttendanceStatus CHECK (
            attendance_status IS NULL
            OR attendance_status IN ('OnTime', 'Late', 'EarlyLeave', 'Absent')
        ),
        CONSTRAINT CK_WorkSchedule_CheckTime CHECK (
            check_in_time IS NULL
            OR check_out_time IS NULL
            OR check_out_time >= check_in_time
        ),
        CONSTRAINT UQ_WorkSchedule_Employees_Shift_Date UNIQUE (employee_id, shift_id, work_date)
    );

CREATE TABLE
    Batch (
        batch_id INT IDENTITY (1, 1) PRIMARY KEY,
        medicine_id INT NULL,
        supplement_id INT NULL,
        batch_number NVARCHAR (50) NOT NULL,
        mfg_date DATE NOT NULL,
        expiry_date DATE NOT NULL,
        quantity_in_stock INT NOT NULL DEFAULT 0,
        batch_status NVARCHAR (30) NOT NULL DEFAULT 'Valid',
        CONSTRAINT FK_Batch_Medicine FOREIGN KEY (medicine_id) REFERENCES Medicine (medicine_id),
        CONSTRAINT FK_Batch_DietarySupplement FOREIGN KEY (supplement_id) REFERENCES DietarySupplement (supplement_id),
        CONSTRAINT CK_Batch_Product CHECK (
            (
                medicine_id IS NOT NULL
                AND supplement_id IS NULL
            )
            OR (
                medicine_id IS NULL
                AND supplement_id IS NOT NULL
            )
        ),
        CONSTRAINT CK_Batch_Quantity CHECK (quantity_in_stock >= 0),
        CONSTRAINT CK_Batch_Dates CHECK (expiry_date > mfg_date),
        CONSTRAINT CK_Batch_Status CHECK (
            batch_status IN ('Valid', 'NearExpiry', 'Expired', 'OutOfStock')
        )
    );

CREATE TABLE
    ImportReceipt (
        import_id INT IDENTITY (1, 1) PRIMARY KEY,
        supplier_id INT NOT NULL,
        employee_id INT NOT NULL,
        import_code NVARCHAR (30) NOT NULL UNIQUE,
        import_date DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        total_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
        import_source NVARCHAR (30) NOT NULL,
        notes NVARCHAR (255) NULL,
        status NVARCHAR (30) NOT NULL DEFAULT 'Draft',
        CONSTRAINT FK_ImportReceipt_Supplier FOREIGN KEY (supplier_id) REFERENCES Supplier (supplier_id),
        CONSTRAINT FK_ImportReceipt_Employees FOREIGN KEY (employee_id) REFERENCES Employees (employee_id),
        CONSTRAINT CK_ImportReceipt_TotalAmount CHECK (total_amount >= 0),
        CONSTRAINT CK_ImportReceipt_Source CHECK (import_source IN ('ManualEntry', 'ExcelImport')),
        CONSTRAINT CK_ImportReceipt_Status CHECK (status IN ('Draft', 'Completed', 'Cancelled'))
    );

CREATE TABLE
    ImportDetail (
        import_detail_id INT IDENTITY (1, 1) PRIMARY KEY,
        import_id INT NOT NULL,
        batch_id INT NOT NULL,
        quantity_imported INT NOT NULL,
        unit_price DECIMAL(18, 2) NOT NULL,
        line_total AS (
            CONVERT(DECIMAL(18, 2), quantity_imported * unit_price)
        ) PERSISTED,
        CONSTRAINT FK_ImportDetail_ImportReceipt FOREIGN KEY (import_id) REFERENCES ImportReceipt (import_id),
        CONSTRAINT FK_ImportDetail_Batch FOREIGN KEY (batch_id) REFERENCES Batch (batch_id),
        CONSTRAINT CK_ImportDetail_Quantity CHECK (quantity_imported > 0),
        CONSTRAINT CK_ImportDetail_UnitPrice CHECK (unit_price >= 0)
    );

CREATE TABLE
    Stocktake (
        stocktake_id INT IDENTITY (1, 1) PRIMARY KEY,
        employee_id INT NOT NULL,
        stocktake_code NVARCHAR (30) NOT NULL UNIQUE,
        stocktake_date DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        status NVARCHAR (30) NOT NULL DEFAULT 'InProgress',
        notes NVARCHAR (255) NULL,
        CONSTRAINT FK_Stocktake_Employees FOREIGN KEY (employee_id) REFERENCES Employees (employee_id),
        CONSTRAINT CK_Stocktake_Status CHECK (
            status IN ('InProgress', 'Reconciled', 'Cancelled')
        )
    );

CREATE TABLE
    StocktakeDetail (
        stocktake_detail_id INT IDENTITY (1, 1) PRIMARY KEY,
        stocktake_id INT NOT NULL,
        batch_id INT NOT NULL,
        system_qty INT NOT NULL,
        physical_qty INT NOT NULL,
        discrepancy_qty AS (physical_qty - system_qty) PERSISTED,
        adjustment_reason NVARCHAR (50) NULL,
        image_url NVARCHAR (255) NULL,
        CONSTRAINT FK_StocktakeDetail_Stocktake FOREIGN KEY (stocktake_id) REFERENCES Stocktake (stocktake_id),
        CONSTRAINT FK_StocktakeDetail_Batch FOREIGN KEY (batch_id) REFERENCES Batch (batch_id),
        CONSTRAINT UQ_StocktakeDetail_Batch UNIQUE (stocktake_id, batch_id),
        CONSTRAINT CK_StocktakeDetail_SystemQty CHECK (system_qty >= 0),
        CONSTRAINT CK_StocktakeDetail_PhysicalQty CHECK (physical_qty >= 0),
        CONSTRAINT CK_StocktakeDetail_AdjustmentReason CHECK (
            adjustment_reason IS NULL
            OR adjustment_reason IN (
                'Damaged',
                'Expired',
                'Loss',
                'CountError',
                'Other'
            )
        )
    );

CREATE TABLE
    Prescription (
        prescription_id INT IDENTITY (1, 1) PRIMARY KEY,
        prescription_code NVARCHAR (50) NOT NULL UNIQUE,
        customer_id INT NULL,
        doctor_name NVARCHAR (100) NOT NULL,
        clinic_name NVARCHAR (150) NULL,
        diagnosis NVARCHAR (255) NULL,
        prescription_date DATE NOT NULL,
        prescription_image_url NVARCHAR (255) NULL,
        notes NVARCHAR (255) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        CONSTRAINT FK_Prescription_Customer FOREIGN KEY (customer_id) REFERENCES Customer (customer_id)
    );

CREATE TABLE
    PrescriptionDetail (
        prescription_detail_id INT IDENTITY (1, 1) PRIMARY KEY,
        prescription_id INT NOT NULL,
        medicine_id INT NOT NULL,
        prescribed_quantity INT NOT NULL,
        dosage NVARCHAR (255) NOT NULL,
        usage_instruction NVARCHAR (255) NULL,
        duration NVARCHAR (100) NULL,
        CONSTRAINT FK_PrescriptionDetail_Prescription FOREIGN KEY (prescription_id) REFERENCES Prescription (prescription_id),
        CONSTRAINT FK_PrescriptionDetail_Medicine FOREIGN KEY (medicine_id) REFERENCES Medicine (medicine_id),
        CONSTRAINT CK_PrescriptionDetail_Quantity CHECK (prescribed_quantity > 0)
    );

CREATE TABLE
    Invoice (
        invoice_id INT IDENTITY (1, 1) PRIMARY KEY,
        customer_id INT NULL,
        employee_id INT NOT NULL,
        schedule_id INT NOT NULL,
        promotion_id INT NULL,
        invoice_code NVARCHAR (30) NOT NULL UNIQUE,
        invoice_date DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        subtotal DECIMAL(18, 2) NOT NULL,
        discount_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
        total_amount DECIMAL(18, 2) NOT NULL,
        payment_method NVARCHAR (30) NULL,
        transaction_code NVARCHAR (100) NULL,
        payment_status NVARCHAR (30) NOT NULL DEFAULT 'Unpaid',
        status NVARCHAR (30) NOT NULL DEFAULT 'Completed',
        CONSTRAINT FK_Invoice_Customer FOREIGN KEY (customer_id) REFERENCES Customer (customer_id),
        CONSTRAINT FK_Invoice_Employees FOREIGN KEY (employee_id) REFERENCES Employees (employee_id),
        CONSTRAINT FK_Invoice_WorkSchedule FOREIGN KEY (schedule_id) REFERENCES WorkSchedule (schedule_id),
        CONSTRAINT FK_Invoice_Promotion FOREIGN KEY (promotion_id) REFERENCES Promotion (promotion_id),
        CONSTRAINT CK_Invoice_Amounts CHECK (
            subtotal >= 0
            AND discount_amount >= 0
            AND discount_amount <= subtotal
            AND total_amount = subtotal - discount_amount
        ),
        CONSTRAINT CK_Invoice_PaymentMethod CHECK (
            payment_method IS NULL
            OR payment_method IN ('Cash', 'QRTransfer', 'Card')
        ),
        CONSTRAINT CK_Invoice_PaymentStatus CHECK (payment_status IN ('Paid', 'Unpaid')),
        CONSTRAINT CK_Invoice_Status CHECK (
            status IN ('Completed', 'PartiallyReturned', 'FullyReturned')
        )
    );

CREATE TABLE
    InvoiceDetail (
        invoice_detail_id INT IDENTITY (1, 1) PRIMARY KEY,
        invoice_id INT NOT NULL,
        batch_id INT NOT NULL,
        prescription_detail_id INT NULL,
        quantity INT NOT NULL,
        unit_price DECIMAL(18, 2) NOT NULL,
        discount_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
        line_total AS (
            CONVERT(
                DECIMAL(18, 2),
                quantity * unit_price - discount_amount
            )
        ) PERSISTED,
        CONSTRAINT FK_InvoiceDetail_Invoice FOREIGN KEY (invoice_id) REFERENCES Invoice (invoice_id),
        CONSTRAINT FK_InvoiceDetail_Batch FOREIGN KEY (batch_id) REFERENCES Batch (batch_id),
        CONSTRAINT FK_InvoiceDetail_PrescriptionDetail FOREIGN KEY (prescription_detail_id) REFERENCES PrescriptionDetail (prescription_detail_id),
        CONSTRAINT CK_InvoiceDetail_Quantity CHECK (quantity > 0),
        CONSTRAINT CK_InvoiceDetail_UnitPrice CHECK (unit_price >= 0),
        CONSTRAINT CK_InvoiceDetail_Discount CHECK (
            discount_amount >= 0
            AND discount_amount <= quantity * unit_price
        )
    );

CREATE TABLE
    InvoicePrescription (
        invoice_id INT NOT NULL,
        prescription_id INT NOT NULL,
        CONSTRAINT PK_InvoicePrescription PRIMARY KEY (invoice_id, prescription_id),
        CONSTRAINT FK_InvoicePrescription_Invoice FOREIGN KEY (invoice_id) REFERENCES Invoice (invoice_id),
        CONSTRAINT FK_InvoicePrescription_Prescription FOREIGN KEY (prescription_id) REFERENCES Prescription (prescription_id)
    );

CREATE TABLE
    ReturnReceipt (
        return_id INT IDENTITY (1, 1) PRIMARY KEY,
        invoice_id INT NOT NULL,
        employee_id INT NOT NULL,
        return_code NVARCHAR (30) NOT NULL UNIQUE,
        return_date DATETIME2 NOT NULL DEFAULT SYSDATETIME (),
        return_reason NVARCHAR (255) NOT NULL,
        refund_amount DECIMAL(18, 2) NOT NULL DEFAULT 0,
        refund_method NVARCHAR (30) NULL,
        status NVARCHAR (30) NOT NULL DEFAULT 'Pending',
        CONSTRAINT FK_ReturnReceipt_Invoice FOREIGN KEY (invoice_id) REFERENCES Invoice (invoice_id),
        CONSTRAINT FK_ReturnReceipt_Employees FOREIGN KEY (employee_id) REFERENCES Employees (employee_id),
        CONSTRAINT CK_ReturnReceipt_RefundAmount CHECK (refund_amount >= 0),
        CONSTRAINT CK_ReturnReceipt_RefundMethod CHECK (
            refund_method IN ('Cash', 'BankTransfer', 'QRTransfer')
        ),
        CONSTRAINT CK_ReturnReceipt_Status CHECK (
            status IN ('Pending', 'Approved', 'Rejected', 'Completed')
        )
    );

CREATE TABLE
    ReturnDetail (
        return_detail_id INT IDENTITY (1, 1) PRIMARY KEY,
        return_id INT NOT NULL,
        invoice_detail_id INT NOT NULL,
        quantity_returned INT NOT NULL,
        refund_unit_price DECIMAL(18, 2) NOT NULL,
        item_condition NVARCHAR (30) NOT NULL,
        CONSTRAINT FK_ReturnDetail_ReturnReceipt FOREIGN KEY (return_id) REFERENCES ReturnReceipt (return_id),
        CONSTRAINT FK_ReturnDetail_InvoiceDetail FOREIGN KEY (invoice_detail_id) REFERENCES InvoiceDetail (invoice_detail_id),
        CONSTRAINT UQ_ReturnDetail_Return_InvoiceDetail UNIQUE (return_id, invoice_detail_id),
        CONSTRAINT CK_ReturnDetail_Quantity CHECK (quantity_returned > 0),
        CONSTRAINT CK_ReturnDetail_RefundPrice CHECK (refund_unit_price >= 0),
        CONSTRAINT CK_ReturnDetail_ItemCondition CHECK (item_condition IN ('Restock', 'Dispose'))
    );

CREATE UNIQUE INDEX UQ_Batch_Medicine_Number ON Batch (medicine_id, batch_number)
WHERE
    medicine_id IS NOT NULL;

CREATE UNIQUE INDEX UQ_Batch_Supplement_Number ON Batch (supplement_id, batch_number)
WHERE
    supplement_id IS NOT NULL;