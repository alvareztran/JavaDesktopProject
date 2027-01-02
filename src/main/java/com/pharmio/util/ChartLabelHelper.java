package com.pharmio.util;

import javafx.scene.Node;
import javafx.scene.Group;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;

/**
 * Adds the exact value as a hover tooltip instead of drawing labels over bars.
 * Inline labels become unreadable when a chart has many categories or long values.
 */
public final class ChartLabelHelper {

    private ChartLabelHelper() {
    }

    public static void attachBarLabels(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null) {
                    addTooltip(newNode, data.getYValue());
                }
            });
            if (data.getNode() != null) {
                addTooltip(data.getNode(), data.getYValue());
            }
        }
    }

    /** Adds compact numeric labels above non-zero bars. */
    public static void attachInlineBarLabels(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null && data.getYValue().doubleValue() != 0) {
                    addInlineLabel(newNode, data.getYValue());
                }
            });
            if (data.getNode() != null && data.getYValue().doubleValue() != 0) {
                addInlineLabel(data.getNode(), data.getYValue());
            }
        }
    }

    /** Adds compact numeric labels beside non-zero points on a line chart. */
    public static void attachInlineLineLabels(XYChart.Series<String, Number> series) {
        for (XYChart.Data<String, Number> data : series.getData()) {
            data.nodeProperty().addListener((obs, oldNode, newNode) -> {
                if (newNode != null && data.getYValue().doubleValue() != 0) {
                    addInlinePointLabel(newNode, data.getYValue());
                }
            });
            if (data.getNode() != null && data.getYValue().doubleValue() != 0) {
                addInlinePointLabel(data.getNode(), data.getYValue());
            }
        }
    }

    private static void addInlinePointLabel(Node pointNode, Number value) {
        if (!(pointNode instanceof javafx.scene.layout.StackPane point)) return;
        if (point.getProperties().containsKey("inline-value-label")) return;
        point.getProperties().put("inline-value-label", Boolean.TRUE);
        String formatted = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(value.longValue());
        Label label = new Label(formatted);
        label.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0F172A;"
                + "-fx-background-color: white; -fx-padding: 0 2 0 2;");
        label.setMouseTransparent(true);
        Group holder = new Group(label);
        holder.setManaged(false);
        point.getChildren().add(holder);
        Runnable position = () -> {
            label.applyCss();
            label.autosize();
            holder.setLayoutX((point.getBoundsInLocal().getWidth() - label.getWidth()) / 2);
            if (point.getLayoutY() < label.getHeight() + 10) {
                holder.setLayoutY(14);
            } else {
                holder.setLayoutY(-label.getHeight() - 6);
            }
        };
        point.boundsInLocalProperty().addListener((obs, oldBounds, newBounds) -> position.run());
        position.run();
    }

    private static void addInlineLabel(Node barNode, Number value) {
        if (!(barNode instanceof javafx.scene.layout.StackPane bar)) return;
        if (bar.getProperties().containsKey("inline-value-label")) return;
        bar.getProperties().put("inline-value-label", Boolean.TRUE);
        Label label = new Label(String.valueOf(value.intValue()));
        label.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0F172A;"
                + "-fx-background-color: white; -fx-padding: 0 2 0 2;");
        label.setMouseTransparent(true);
        Group holder = new Group(label);
        holder.setManaged(false);
        bar.getChildren().add(holder);
        Runnable position = () -> {
            label.applyCss();
            label.autosize();
            holder.setLayoutX((bar.getBoundsInLocal().getWidth() - label.getWidth()) / 2);
            label.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #0F172A;"
                    + "-fx-background-color: white; -fx-padding: 0 2 0 2;");
            double desiredY = -label.getHeight() - 4;
            double minAllowedY = -bar.getLayoutY() + 2;
            holder.setLayoutY(Math.max(desiredY, minAllowedY));
        };
        bar.boundsInLocalProperty().addListener((obs, oldBounds, newBounds) -> position.run());
        position.run();
    }

    private static void addTooltip(Node barNode, Number value) {
        if (barNode.getProperties().containsKey(ChartLabelHelper.class)) return;
        Tooltip.install(barNode, new Tooltip(String.valueOf(value)));
        barNode.getProperties().put(ChartLabelHelper.class, Boolean.TRUE);
    }

    public static void forceTickRotation(javafx.scene.chart.CategoryAxis axis, double angle) {
        javafx.application.Platform.runLater(() -> {
            for (Node n : axis.getChildrenUnmodifiable()) {
                if (n instanceof javafx.scene.text.Text t) {
                    t.setRotate(angle);
                }
            }
        });
    }
}
