package com.pharmio.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * UI-stage model representing a shared Category (MEDICINE or
 * DIETARY_SUPPLEMENT).
 */
public class Category {
    private final StringProperty categoryId = new SimpleStringProperty();
    private final StringProperty categoryName = new SimpleStringProperty();
    private final StringProperty productType = new SimpleStringProperty();
    private final StringProperty description = new SimpleStringProperty();
    private final StringProperty createdDate = new SimpleStringProperty();
    private final IntegerProperty productCount = new SimpleIntegerProperty();

    public Category(String categoryId, String categoryName, String productType,
            String description, String createdDate, int productCount) {
        this.categoryId.set(categoryId);
        this.categoryName.set(categoryName);
        this.productType.set(productType);
        this.description.set(description);
        this.createdDate.set(createdDate);
        this.productCount.set(productCount);
    }

    public String getCategoryId() {
        return categoryId.get();
    }

    public void setCategoryId(String v) {
        categoryId.set(v);
    }

    public StringProperty categoryIdProperty() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName.get();
    }

    public void setCategoryName(String v) {
        categoryName.set(v);
    }

    public StringProperty categoryNameProperty() {
        return categoryName;
    }

    public String getProductType() {
        return productType.get();
    }

    public void setProductType(String v) {
        productType.set(v);
    }

    public StringProperty productTypeProperty() {
        return productType;
    }

    public String getDescription() {
        return description.get();
    }

    public void setDescription(String v) {
        description.set(v);
    }

    public StringProperty descriptionProperty() {
        return description;
    }

    public String getCreatedDate() {
        return createdDate.get();
    }

    public void setCreatedDate(String v) {
        createdDate.set(v);
    }

    public StringProperty createdDateProperty() {
        return createdDate;
    }

    public int getProductCount() {
        return productCount.get();
    }

    public void setProductCount(int v) {
        productCount.set(v);
    }

    public IntegerProperty productCountProperty() {
        return productCount;
    }
}
