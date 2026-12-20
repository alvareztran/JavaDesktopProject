package com.pharmio.util;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Renders crisp Lucide (https://lucide.dev/icons/) outline icons using JavaFX
 * SVGPath
 * on a 24x24 viewBox, scaled to the requested pixel size.
 */
public final class LucideIcon {

    public enum Icon {
        LAYOUT_DASHBOARD("M3 3h7v9H3z M14 3h7v5h-7z M14 12h7v9h-7z M3 16h7v5H3z"),
        USERS("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M22 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75"),
        PILL("M10.5 20.5 21 10a4.95 4.95 0 1 0-7-7L3.5 13.5a4.95 4.95 0 1 0 7 7Z M8.5 8.5l7 7"),
        GRID("M3 3h7v7H3z M14 3h7v7h-7z M14 14h7v7h-7z M3 14h7v7H3z"),
        TRUCK("M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2 M15 18H9 M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14 M17 18a2 2 0 1 0 0-4 2 2 0 0 0 0 4z M7 18a2 2 0 1 0 0-4 2 2 0 0 0 0 4z"),
        USER_CHECK("M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M16 11l2 2 4-4"),
        USER_ROUND_CHECK("M2 21a8 8 0 0 1 13.292-6 M10 13a5 5 0 1 0 0-10 5 5 0 0 0 0 10z M16 19l2 2 4-4"),
        LOG_OUT("M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4 M16 17l5-5-5-5 M21 12H9"),
        FILTER("M22 3H2l8 9.46V19l4 2v-8.54L22 3z"),
        LEAF("M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z M2 21c0-3 1.85-5.36 5.08-6C9.5 14.52 12 13 13 12"),
        CHECK_CIRCLE("M22 11.08V12a10 10 0 1 1-5.93-9.14 M22 4 12 14.01l-3-3"),
        BUILDING(
                "M6 22V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v18Z M6 12H4a2 2 0 0 0-2 2v6a2 2 0 0 0 2 2h2 M18 9h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-2 M10 6h4 M10 10h4 M10 14h4 M10 18h4"),
        BAR_CHART("M12 20V10 M18 20V4 M6 20v-4"),
        DATABASE(
                "M12 5c4.97 0 9-1.12 9-2.5S16.97 0 12 0 3 1.12 3 2.5 7.03 5 12 5z M3 5v14c0 1.38 4.03 2.5 9 2.5s9-1.12 9-2.5V5 M3 12c0 1.38 4.03 2.5 9 2.5s9-1.12 9-2.5");

        private final String pathData;

        Icon(String pathData) {
            this.pathData = pathData;
        }

        public String getPathData() {
            return pathData;
        }
    }

    private LucideIcon() {
    }

    public static Node create(Icon icon, double sizePx, String hexColor) {
        SVGPath svg = new SVGPath();
        svg.setContent(icon.getPathData());
        svg.setFill(Color.TRANSPARENT);
        svg.setStroke(Color.web(hexColor));
        svg.setStrokeWidth(2.0);
        svg.setStrokeLineCap(StrokeLineCap.ROUND);
        svg.setStrokeLineJoin(StrokeLineJoin.ROUND);

        double scale = sizePx / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);

        Group group = new Group(svg);
        StackPane wrapper = new StackPane(group);
        wrapper.setMinSize(sizePx, sizePx);
        wrapper.setPrefSize(sizePx, sizePx);
        wrapper.setMaxSize(sizePx, sizePx);
        return wrapper;
    }
}
