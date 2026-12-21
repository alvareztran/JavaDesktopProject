package com.pharmio.util;

import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.function.Function;

/**
 * Turns a standard ComboBox into a searchable dropdown with a capped visible row count.
 */
public final class SearchableComboBox {

    private SearchableComboBox() {
    }

    public static <T> void makeSearchable(ComboBox<T> comboBox, ObservableList<T> allItems, Function<T, String> textExtractor) {
        comboBox.setVisibleRowCount(8);
        comboBox.setEditable(true);
        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(T object) {
                return object == null ? "" : textExtractor.apply(object);
            }

            @Override
            public T fromString(String string) {
                if (string == null) return null;
                return allItems.stream()
                        .filter(item -> textExtractor.apply(item).equals(string))
                        .findFirst()
                        .orElse(comboBox.getValue());
            }
        });

        FilteredList<T> filtered = new FilteredList<>(allItems, p -> true);
        comboBox.setItems(filtered);

        TextField editor = comboBox.getEditor();
        editor.textProperty().addListener((obs, oldText, newText) -> {
            T selected = comboBox.getSelectionModel().getSelectedItem();
            if (selected != null && textExtractor.apply(selected).equals(newText)) {
                return;
            }
            String query = newText == null ? "" : newText.trim().toLowerCase();
            filtered.setPredicate(item -> query.isEmpty() || textExtractor.apply(item).toLowerCase().contains(query));
            if (comboBox.isFocused() && !comboBox.isShowing() && !query.isEmpty()) {
                comboBox.show();
            }
        });
    }
}
