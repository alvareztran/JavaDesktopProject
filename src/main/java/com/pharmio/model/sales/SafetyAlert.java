package com.pharmio.model.sales;

/**
 * Represents a single clinical/dispensing safety warning identified by DrugSafetyService.
 */
public class SafetyAlert {
    public enum Severity {
        DANGER,
        WARNING,
        INFO
    }

    private final Severity severity;
    private final String category;
    private final String title;
    private final String detail;

    public SafetyAlert(Severity severity, String category, String title, String detail) {
        this.severity = severity;
        this.category = category;
        this.title = title;
        this.detail = detail;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getDetail() {
        return detail;
    }
}
