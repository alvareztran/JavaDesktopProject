package com.pharmio.util;

import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableView;

import java.util.List;

/**
 * Reusable pagination helper for management TableViews backed by a FilteredList.
 */
public final class TablePaginationHelper {

    public static final int DEFAULT_PAGE_SIZE = 10;

    private TablePaginationHelper() {
    }

    public static <T> void bind(TableView<T> table, Pagination pagination, FilteredList<T> filteredData, int pageSize) {
        Runnable updatePagination = () -> {
            int total = filteredData.size();
            int pageCount = Math.max(1, (int) Math.ceil((double) total / pageSize));
            pagination.setPageCount(pageCount);
            if (pagination.getCurrentPageIndex() >= pageCount) {
                pagination.setCurrentPageIndex(0);
            }
            updateTablePage(table, filteredData, pagination.getCurrentPageIndex(), pageSize);
        };

        pagination.currentPageIndexProperty().addListener((obs, oldIdx, newIdx) ->
                updateTablePage(table, filteredData, newIdx.intValue(), pageSize));

        filteredData.addListener((ListChangeListener<T>) c -> updatePagination.run());
        updatePagination.run();
    }

    private static <T> void updateTablePage(TableView<T> table, FilteredList<T> filteredData, int pageIndex, int pageSize) {
        int fromIndex = pageIndex * pageSize;
        if (fromIndex >= filteredData.size()) {
            table.setItems(FXCollections.observableArrayList());
            return;
        }
        int toIndex = Math.min(fromIndex + pageSize, filteredData.size());
        List<T> pageItems = filteredData.subList(fromIndex, toIndex);
        table.setItems(FXCollections.observableArrayList(pageItems));
    }
}
