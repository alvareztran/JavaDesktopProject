-- ============================================================================
-- PHARMIO PHARMACY MANAGEMENT SYSTEM - SEED DATA FOR PharmioDB
-- Run this script AFTER database/db.sql
-- ============================================================================
-- 1. Staff
INSERT INTO
    Staff (
        staff_code,
        full_name,
        gender,
        dob,
        phone,
        email,
        address,
        job_title,
        date_hired,
        status
    )
VALUES
    (
        N'STF-001',
        N'Nguyen Van Admin',
        N'Male',
        '1990-01-15',
        N'0901234567',
        N'admin@pharmio.vn',
        N'Can Tho',
        N'System Administrator',
        '2024-01-01',
        1
    ),
    (
        N'STF-002',
        N'Tran Thi Lan',
        N'Female',
        '1994-05-20',
        N'0912345678',
        N'lan.tran@pharmio.vn',
        N'Ninh Kieu, Can Tho',
        N'Lead Pharmacist',
        '2024-03-10',
        1
    ),
    (
        N'STF-003',
        N'Le Hoang Minh',
        N'Male',
        '1995-08-12',
        N'0923456789',
        N'minh.le@pharmio.vn',
        N'Binh Thuy, Can Tho',
        N'Pharmacist',
        '2024-06-01',
        1
    ),
    (
        N'STF-004',
        N'Pham Van Hung',
        N'Male',
        '1992-11-03',
        N'0934567890',
        N'hung.pham@pharmio.vn',
        N'Cai Rang, Can Tho',
        N'Warehouse Staff',
        '2024-04-15',
        1
    ),
    (
        N'STF-005',
        N'Vo Thi Thu Ha',
        N'Female',
        '1988-09-25',
        N'0945678901',
        N'ha.vo@pharmio.vn',
        N'Ninh Kieu, Can Tho',
        N'Pharmacy Manager',
        '2024-01-05',
        1
    );

-- 2. Account
INSERT INTO
    Account (staff_id, username, password_hash, role, status)
VALUES
    (1, N'admin', N'admin123', N'Admin', 1),
    (2, N'pharmacist01', N'123456', N'Pharmacist', 1),
    (3, N'pharmacist02', N'123456', N'Pharmacist', 1),
    (
        4,
        N'warehouse01',
        N'123456',
        N'WarehouseStaff',
        1
    ),
    (5, N'manager01', N'123456', N'Manager', 1);

-- 3. Category
INSERT INTO
    Category (category_name, product_type, description)
VALUES
    (
        N'Pain Relief',
        N'Medicine',
        N'Analgesics and antipyretics'
    ),
    (
        N'Antibiotics',
        N'Medicine',
        N'Prescription antibacterial medicines'
    ),
    (
        N'Cardiovascular',
        N'Medicine',
        N'Blood pressure and heart medications'
    ),
    (
        N'Respiratory',
        N'Medicine',
        N'Allergy and respiratory relief'
    ),
    (
        N'Digestive',
        N'Medicine',
        N'Gastrointestinal medications'
    ),
    (
        N'Vitamins & Minerals',
        N'DietarySupplement',
        N'Daily vitamin and mineral supplements'
    ),
    (
        N'Digestive Health',
        N'DietarySupplement',
        N'Probiotics and digestive enzymes'
    );

-- 4. Supplier
INSERT INTO
    Supplier (
        supplier_name,
        contact_person,
        phone,
        address,
        email,
        status
    )
VALUES
    (
        N'DHG Pharma',
        N'Nguyen Minh Tuan',
        N'02923891433',
        N'288 Nguyen Van Cu, Ninh Kieu, Can Tho',
        N'sales@dhgpharma.com.vn',
        1
    ),
    (
        N'Imexpharm',
        N'Tran Thi Ngoc',
        N'02773851941',
        N'04 Duong 30/4, Cao Lanh, Dong Thap',
        N'contact@imexpharm.com',
        1
    ),
    (
        N'Sanofi Vietnam',
        N'Le Quoc Huy',
        N'02838298526',
        N'10 Ham Nghi, District 1, HCMC',
        N'vn.support@sanofi.com',
        1
    ),
    (
        N'Stada Vietnam',
        N'Pham Van Khanh',
        N'02743767241',
        N'40 Dai lo Tu Do, Binh Duong',
        N'info@stada.com.vn',
        0
    );

-- 5. Medicine
INSERT INTO
    Medicine (
        category_id,
        medicine_code,
        medicine_name,
        brand,
        active_ingredient,
        unit,
        selling_price,
        min_stock_level,
        description,
        prescription_required,
        status
    )
VALUES
    (
        1,
        N'PARA500',
        N'Paracetamol 500mg',
        N'DHG Pharma',
        N'Paracetamol 500mg',
        N'Box',
        25000,
        20,
        N'Pain reliever and fever reducer.',
        0,
        1
    ),
    (
        2,
        N'AMOX500',
        N'Amoxicillin 500mg',
        N'Imexpharm',
        N'Amoxicillin 500mg',
        N'Box',
        58000,
        15,
        N'Broad-spectrum penicillin antibiotic.',
        1,
        1
    ),
    (
        3,
        N'AMLO5',
        N'Amlodipine 5mg',
        N'Stada',
        N'Amlodipine 5mg',
        N'Box',
        45000,
        10,
        N'Calcium channel blocker for hypertension.',
        1,
        1
    ),
    (
        4,
        N'CETI10',
        N'Cetirizine 10mg',
        N'Sanofi',
        N'Cetirizine HCl 10mg',
        N'Box',
        32000,
        15,
        N'Antihistamine for allergy relief.',
        0,
        1
    ),
    (
        5,
        N'OMEP20',
        N'Omeprazole 20mg',
        N'DHG Pharma',
        N'Omeprazole 20mg',
        N'Box',
        48000,
        12,
        N'Proton pump inhibitor for acid reflux.',
        1,
        0
    );

-- 6. DietarySupplement
INSERT INTO
    DietarySupplement (
        category_id,
        supplement_code,
        supplement_name,
        brand,
        unit,
        selling_price,
        min_stock_level,
        health_benefits,
        target_users,
        recommended_dosage,
        approval_status,
        status
    )
VALUES
    (
        6,
        N'VITC1000',
        N'Vitamin C 1000mg',
        N'DHG Pharma',
        N'Bottle',
        120000,
        10,
        N'Boosts immune system',
        N'Adults',
        N'1 tablet daily',
        N'Approved',
        1
    ),
    (
        7,
        N'PROB10B',
        N'Probiotic 10B CFU',
        N'Sanofi',
        N'Box',
        185000,
        8,
        N'Supports gut health',
        N'Adults & Children',
        N'1 sachet daily',
        N'Approved',
        1
    );

-- 7. Customer
INSERT INTO
    Customer (
        full_name,
        gender,
        dob,
        phone,
        address,
        allergies,
        medical_history
    )
VALUES
    (
        N'Nguyen Thi Mai',
        N'Female',
        '1992-05-14',
        N'0909111222',
        N'12 Hoa Binh, Ninh Kieu, Can Tho',
        N'None',
        N'None'
    ),
    (
        N'Tran Van Nam',
        N'Male',
        '1985-11-02',
        N'0918333444',
        N'45 30/4 Street, Ninh Kieu, Can Tho',
        N'Penicillin',
        N'Hypertension'
    ),
    (
        N'Le Thi Hong',
        N'Female',
        '1998-08-22',
        N'0939555666',
        N'88 Mau Than, Ninh Kieu, Can Tho',
        N'None',
        N'None'
    ),
    (
        N'Pham Quoc Viet',
        N'Male',
        '1979-03-19',
        N'0977888999',
        N'102 Cach Mang Thang 8, Binh Thuy, Can Tho',
        N'Aspirin',
        N'Gastritis'
    );

-- 8. WorkShift & WorkSchedule
INSERT INTO
    WorkShift (shift_name, start_time, end_time, description)
VALUES
    (
        N'Morning Shift',
        '07:00:00',
        '13:00:00',
        N'Morning pharmacy shift'
    ),
    (
        N'Afternoon Shift',
        '13:00:00',
        '19:00:00',
        N'Afternoon pharmacy shift'
    );

INSERT INTO
    WorkSchedule (
        staff_id,
        shift_id,
        work_date,
        schedule_status,
        attendance_status
    )
VALUES
    (2, 1, '2026-12-20', N'Confirmed', N'OnTime'),
    (3, 2, '2026-12-20', N'Confirmed', N'OnTime');

-- 9. Batch, ImportReceipt, ImportDetail
INSERT INTO
    Batch (
        medicine_id,
        batch_number,
        mfg_date,
        expiry_date,
        quantity_in_stock,
        batch_status
    )
VALUES
    (
        1,
        N'BATCH-PARA-01',
        '2026-01-10',
        '2028-01-10',
        100,
        N'Valid'
    ),
    (
        2,
        N'BATCH-AMOX-01',
        '2026-02-01',
        '2028-02-01',
        60,
        N'Valid'
    ),
    (
        3,
        N'BATCH-AMLO-01',
        '2026-01-15',
        '2028-01-15',
        40,
        N'Valid'
    ),
    (
        4,
        N'BATCH-CETI-01',
        '2026-03-01',
        '2028-03-01',
        80,
        N'Valid'
    );

INSERT INTO
    ImportReceipt (
        supplier_id,
        staff_id,
        import_code,
        total_amount,
        import_source,
        status
    )
VALUES
    (
        1,
        4,
        N'IMP-2026-001',
        1800000,
        N'ManualEntry',
        N'Completed'
    ),
    (
        2,
        4,
        N'IMP-2026-002',
        2520000,
        N'ManualEntry',
        N'Completed'
    ),
    (
        3,
        4,
        N'IMP-2026-003',
        1760000,
        N'ManualEntry',
        N'Completed'
    );

INSERT INTO
    ImportDetail (
        import_id,
        batch_id,
        quantity_imported,
        unit_price
    )
VALUES
    (1, 1, 100, 18000),
    (2, 2, 60, 42000),
    (3, 4, 80, 22000);