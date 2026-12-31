package com.pharmio.util;

import javafx.collections.FXCollections;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Shared helpers for the statistics screens. */
public final class ReportCharts {

    private ReportCharts() {
    }

    public static void tilt(BarChart<String, Number> chart) {
        if (chart != null && chart.getXAxis() instanceof CategoryAxis axis) {
            axis.setTickLabelRotation(-30);
        }
    }

    public static <N extends Number> void bar(BarChart<String, Number> chart, Label empty,
                                              String seriesName, Map<String, N> data) {
        boolean hasData = data.values().stream().anyMatch(value -> value.doubleValue() != 0);
        chart.setVisible(hasData);
        chart.setManaged(hasData);
        empty.setVisible(!hasData);
        empty.setManaged(!hasData);
        if (!hasData) {
            chart.getData().clear();
            return;
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(seriesName);
        data.forEach((label, value) -> {
            if (value.doubleValue() != 0) {
                series.getData().add(new XYChart.Data<>(label, value));
            }
        });
        chart.getData().setAll(series);
        ChartLabelHelper.attachInlineBarLabels(series);
    }

    public static void pie(PieChart chart, Label empty, Map<String, Integer> data) {
        List<PieChart.Data> slices = new ArrayList<>();
        data.forEach((label, count) -> {
            if (count > 0) {
                slices.add(new PieChart.Data(label + " (" + count + ")", count));
            }
        });
        boolean hasData = !slices.isEmpty();
        chart.setVisible(hasData);
        chart.setManaged(hasData);
        empty.setVisible(!hasData);
        empty.setManaged(!hasData);
        chart.setData(FXCollections.observableArrayList(slices));
    }

    public static <N extends Number> Map<String, N> lastEntries(Map<String, N> source, int limit) {
        if (source.size() <= limit) {
            return source;
        }
        List<Map.Entry<String, N>> entries = new ArrayList<>(source.entrySet());
        Map<String, N> kept = new LinkedHashMap<>();
        for (Map.Entry<String, N> entry : entries.subList(entries.size() - limit, entries.size())) {
            kept.put(entry.getKey(), entry.getValue());
        }
        return kept;
    }

    public static <N extends Number> Map<String, N> topByValue(Map<String, N> source, int limit) {
        Map<String, N> ranked = new LinkedHashMap<>();
        source.entrySet().stream()
                .sorted(Comparator.comparingDouble((Map.Entry<String, N> entry) -> entry.getValue().doubleValue()).reversed())
                .limit(limit)
                .forEach(entry -> ranked.put(entry.getKey(), entry.getValue()));
        return ranked;
    }
}
