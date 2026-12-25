UPDATE WorkShift SET start_time = '08:00', end_time = '15:00' WHERE shift_name = N'Morning Shift';
UPDATE WorkShift SET start_time = '14:00', end_time = '22:00' WHERE shift_name = N'Afternoon Shift';
IF NOT EXISTS (SELECT 1 FROM WorkShift WHERE shift_name = N'Morning Shift')
    INSERT INTO WorkShift (shift_name, start_time, end_time) VALUES (N'Morning Shift', '08:00', '15:00');
IF NOT EXISTS (SELECT 1 FROM WorkShift WHERE shift_name = N'Noon Shift')
    INSERT INTO WorkShift (shift_name, start_time, end_time) VALUES (N'Noon Shift', '12:00', '20:00');
IF NOT EXISTS (SELECT 1 FROM WorkShift WHERE shift_name = N'Afternoon Shift')
    INSERT INTO WorkShift (shift_name, start_time, end_time) VALUES (N'Afternoon Shift', '14:00', '22:00');
-- Must come after the inserts
UPDATE WorkShift SET description = N'Noon pharmacy shift' WHERE shift_name = N'Noon Shift';
GO
