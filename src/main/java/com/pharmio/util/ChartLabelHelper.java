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
        }
    }

    private static void addInlineLabel(Node barNode, Number value) {
        if (!(barNode instanceof javafx.scene.layout.StackPane bar)) return;
        Label label = new Label(String.valueOf(value.intValue()));
        label.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
        label.setMouseTransparent(true);
        Group holder = new Group(label);
        holder.setManaged(false);
        bar.getChildren().add(holder);
        Runnable position = () -> {
            label.applyCss();
            label.autosize();
            holder.setLayoutX((bar.getBoundsInLocal().getWidth() - label.getWidth()) / 2);
            holder.setLayoutY(-label.getHeight() - 2);
        };
        bar.boundsInLocalProperty().addListener((obs, oldBounds, newBounds) -> position.run());
        position.run();
    }

    private static void addTooltip(Node barNode, Number value) {
        if (barNode.getProperties().containsKey(ChartLabelHelper.class)) return;
        Tooltip.install(barNode, new Tooltip(String.valueOf(value)));
        barNode.getProperties().put(ChartLabelHelper.class, Boolean.TRUE);
    }
}
