package com.pharmio.util;

import com.pharmio.controller.AttendanceMonitoringController;
import com.pharmio.model.AttendanceRecord;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Adds the staff and attendance menu in code so main_layout.fxml stays untouched. */
public final class AttendanceNav {

    private static Consumer<AttendanceRecord> attendanceOpener;

    /** Opens the Attendance page with the given session selected. */
    public static void openAttendance(AttendanceRecord record) {
        attendanceOpener.accept(record);
    }

    private AttendanceNav() { }

    public static void install(String role, Button anchor, Button reportsToggle, VBox reportsSubMenu,
            Label titleLabel, StackPane content, Consumer<String> resetOtherButtons) {
        VBox nav = (VBox) anchor.getParent();
        List<Button> mine = new ArrayList<>();
        Context ctx = new Context(mine, titleLabel, content, resetOtherButtons);

        if ("Manager".equalsIgnoreCase(role)) {
            int at = nav.getChildren().indexOf(reportsToggle);
            nav.getChildren().add(at++, ctx.button("Employees", "Employees Management", "employee_management", false));
            nav.getChildren().add(at++, ctx.button("Work Schedules", "Work Schedule Management", "schedule_management", false));
            Button attendance = ctx.button("Attendance", "Attendance Monitoring", "attendance_monitoring", false);
            nav.getChildren().add(at, attendance);
            attendanceOpener = record -> FxUtil.run(() -> {
                resetOtherButtons.accept("Attendance Monitoring");
                style(attendance, true);
                FXMLLoader loader = new FXMLLoader(SceneNavigator.resolveResource("/fxml/attendance_monitoring.fxml"));
                javafx.scene.Node view = loader.load();
                loader.<AttendanceMonitoringController>getController().focus(record);
                content.getChildren().setAll(view);
            });
            reportsSubMenu.getChildren().add(ctx.button("Attendance Report", "Attendance Report", "report_attendance", true));
        } else if ("Pharmacist".equalsIgnoreCase(role) || "WarehouseStaff".equalsIgnoreCase(role)) {
            nav.getChildren().add(ctx.button("My Schedule", "My Schedule & Attendance", "my_schedule", false));
        }

        // Clear the highlight when another menu item is opened
        titleLabel.textProperty().addListener((o, old, title) -> mine.forEach(b -> {
            if (!title.equals(b.getUserData())) style(b, false);
        }));
    }

    private record Context(List<Button> mine, Label titleLabel, StackPane content, Consumer<String> reset) {
        Button button(String text, String title, String view, boolean sub) {
            Button b = new Button(text);
            b.setMaxWidth(Double.MAX_VALUE);
            b.setUserData(title);
            b.getProperties().put("sub", sub);
            style(b, false);
            b.setOnAction(e -> FxUtil.run(() -> {
                reset.accept(title);
                style(b, true);
                content.getChildren().setAll((javafx.scene.Node) FXMLLoader.load(
                        SceneNavigator.resolveResource("/fxml/" + view + ".fxml")));
            }));
            mine.add(b);
            return b;
        }
    }

    private static void style(Button b, boolean active) {
        boolean sub = Boolean.TRUE.equals(b.getProperties().get("sub"));
        String base = sub ? "nav-sub-button" : "nav-button";
        b.getStyleClass().removeAll(base, base + "-active");
        b.getStyleClass().add(active ? base + "-active" : base);
        if (!sub) {
            LucideIcon.Icon icon = switch (String.valueOf(b.getText())) {
                case "Employees" -> LucideIcon.Icon.USERS;
                case "Work Schedules", "My Schedule" -> LucideIcon.Icon.CLOCK;
                case "Attendance" -> LucideIcon.Icon.CLIPBOARD_CHECK;
                default -> LucideIcon.Icon.USER_ROUND_CHECK;
            };
            b.setGraphic(LucideIcon.create(icon, 18, active ? "#1E40AF" : "#DBEAFE"));
            b.setGraphicTextGap(10);
        }
    }
}

