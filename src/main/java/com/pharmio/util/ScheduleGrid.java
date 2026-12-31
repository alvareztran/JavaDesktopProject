package com.pharmio.util;

import com.pharmio.dao.ScheduleDAO;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Weekly calendar (shifts by days) shared by the manager and staff pages. */
public final class ScheduleGrid {

  public static final DateTimeFormatter MONTH =
      DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH);
  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

  private ScheduleGrid() {}

  /** Mondays of the weeks in a month. A week belongs to the month that holds its Thursday. */
  public static List<LocalDate> weeks(YearMonth month) {
    List<LocalDate> list = new ArrayList<>();
    LocalDate thursday = month.atDay(1).with(TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY));
    for (; YearMonth.from(thursday).equals(month); thursday = thursday.plusWeeks(1)) {
      list.add(thursday.minusDays(3));
    }
    return list;
  }

  public static String weekTitle(int number, LocalDate monday) {
    return "Week "
        + number
        + ": "
        + FxUtil.DATE.format(monday)
        + " - "
        + FxUtil.DATE.format(monday.plusDays(6));
  }

  private static String time(LocalTime t) {
    return TIME.format(t);
  }

  public static VBox week(
      String title,
      LocalDate monday,
      List<ScheduleDAO.Shift> shifts,
      BiFunction<LocalDate, ScheduleDAO.Shift, Node> content) {
    GridPane grid = new GridPane();
    for (int column = 0; column < 8; column++) {
      ColumnConstraints c = new ColumnConstraints();
      c.setPercentWidth(column == 0 ? 16 : 12);
      grid.getColumnConstraints().add(c);
    }
    grid.add(cell(colored(text("Shift", "section-title"), "#1E40AF"), "#DBEAFE"), 0, 0);
    for (int d = 0; d < 7; d++) {
      LocalDate date = monday.plusDays(d);
      boolean today = date.equals(LocalDate.now());
      grid.add(
          cell(
              colored(
                  text(DAY.format(date).toUpperCase(Locale.ENGLISH), "section-title"),
                  today ? "#FFFFFF" : "#1E40AF"),
              today ? "#2563EB" : "#DBEAFE"),
          d + 1,
          0);
    }
    int row = 1;
    for (ScheduleDAO.Shift shift : shifts) {
      grid.add(
          cell(
              text(
                  shift.name().replace(" Shift", "")
                      + "\n"
                      + time(shift.start())
                      + " - "
                      + time(shift.end()),
                  "text-secondary"),
              "#EFF6FF"),
          0,
          row);
      for (int d = 0; d < 7; d++) {
        LocalDate date = monday.plusDays(d);
        String background =
            date.equals(LocalDate.now())
                ? "#EFF6FF"
                : date.isBefore(LocalDate.now()) ? "#F8FAFC" : "#FFFFFF";
        VBox box = cell(content.apply(date, shift), background);
        box.setMinHeight(64);
        GridPane.setVgrow(box, Priority.SOMETIMES);
        grid.add(box, d + 1, row);
      }
      row++;
    }
    Label header = colored(text(title, "section-title"), "#FFFFFF");
    header.setMaxWidth(Double.MAX_VALUE);
    header.setAlignment(Pos.CENTER);
    header.setStyle(
        header.getStyle()
            + "-fx-background-color: #2563EB; -fx-background-radius: 4; -fx-padding: 8;");
    VBox card = new VBox(10, header, grid);
    card.getStyleClass().add("card");
    card.setStyle("-fx-padding: 14;");
    card.setAlignment(Pos.TOP_CENTER);
    return card;
  }

  private static Label text(String value, String styleClass) {
    Label label = new Label(value);
    label.getStyleClass().add(styleClass);
    label.setStyle("-fx-text-alignment: center;");
    return label;
  }

  private static Label colored(Label label, String color) {
    label.setStyle(label.getStyle() + "-fx-text-fill: " + color + ";");
    return label;
  }

  private static VBox cell(Node content, String background) {
    VBox box = new VBox(4);
    if (content != null) box.getChildren().add(content);
    box.setAlignment(Pos.CENTER);
    box.setStyle(
        "-fx-border-color: #E2E8F0; -fx-border-width: 0.5; -fx-padding: 6; -fx-background-color: "
            + background
            + ";");
    return box;
  }
}
