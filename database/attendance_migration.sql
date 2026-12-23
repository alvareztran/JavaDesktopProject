-- Run on the PHARMIO database. Safe to run more than once.
USE PHARMIO;
GO
IF COL_LENGTH('WorkSchedule', 'updated_by') IS NULL
    ALTER TABLE WorkSchedule ADD updated_by INT NULL;
IF COL_LENGTH('WorkSchedule', 'updated_at') IS NULL
    ALTER TABLE WorkSchedule ADD updated_at DATETIME2 NULL;
GO
UPDATE WorkShift SET start_time = '08:00', end_time = '15:00' WHERE shift_name = N'Morning Shift';
UPDATE WorkShift SET start_time = '14:00', end_time = '22:00' WHERE shift_name = N'Afternoon Shift';
IF NOT EXISTS (SELECT 1 FROM WorkShift WHERE shift_name = N'Morning Shift')
    INSERT INTO WorkShift (shift_name, start_time, end_time) VALUES (N'Morning Shift', '08:00', '15:00');
IF NOT EXISTS (SELECT 1 FROM WorkShift WHERE shift_name = N'Noon Shift')
    INSERT INTO WorkShift (shift_name, start_time, end_time) VALUES (N'Noon Shift', '12:00', '20:00');
IF NOT EXISTS (SELECT 1 FROM WorkShift WHERE shift_name = N'Afternoon Shift')
    INSERT INTO WorkShift (shift_name, start_time, end_time) VALUES (N'Afternoon Shift', '14:00', '22:00');
GO
