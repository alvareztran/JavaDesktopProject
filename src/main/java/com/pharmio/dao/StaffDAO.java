package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.entity.Staff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StaffDAO {

    public List<Staff> findAllActive() throws SQLException {
        List<Staff> list = new ArrayList<>();
        String sql = "SELECT staff_id, staff_code, full_name, job_title FROM Staff WHERE status = 1 ORDER BY staff_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Staff s = new Staff();
                s.setStaffId(rs.getInt("staff_id"));
                s.setStaffCode(rs.getString("staff_code"));
                s.setFullName(rs.getString("full_name"));
                s.setJobTitle(rs.getString("job_title"));
                list.add(s);
            }
        }
        return list;
    }
}
