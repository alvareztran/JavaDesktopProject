package com.pharmio.model;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * UI-stage model representing a Medicine for Medicine Management.
 */
public class Medicine {
    private final StringProperty medicineId = new SimpleStringProperty();
    private final StringProperty medicineCode = new SimpleStringProperty();
    private final StringProperty medicineName = new SimpleStringProperty();
    private final StringProperty category = new SimpleStringProperty();
    private final StringProperty brand = new SimpleStringProperty();
    private final StringProperty activeIngredients = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final DoubleProperty importPrice = new SimpleDoubleProperty();
    private final DoubleProperty sellingPrice = new SimpleDoubleProperty();
    private final IntegerProperty minStockLevel = new SimpleIntegerProperty();
    private final IntegerProperty stockQty = new SimpleIntegerProperty();
    private final StringProperty description = new SimpleStringProperty();
    private final BooleanProperty prescriptionRequired = new SimpleBooleanProperty();
    private final StringProperty status = new SimpleStringProperty();

    public Medicine(String medicineId, String medicineCode, String medicineName, String category,
            String brand, String activeIngredients, String unit, double importPrice,
            double sellingPrice, int minStockLevel, String description,
            boolean prescriptionRequired, String status) {
        this.medicineId.set(medicineId);
        this.medicineCode.set(medicineCode);
        this.medicineName.set(medicineName);
        this.category.set(category);
        this.brand.set(brand);
        this.activeIngredients.set(activeIngredients);
        this.unit.set(unit);
        this.importPrice.set(importPrice);
        this.sellingPrice.set(sellingPrice);
        this.minStockLevel.set(minStockLevel);
        this.description.set(description);
        this.prescriptionRequired.set(prescriptionRequired);
        this.status.set(status);
    }

    public String getMedicineId() {
        return medicineId.get();
    }

    public void setMedicineId(String v) {
        medicineId.set(v);
    }

    public StringProperty medicineIdProperty() {
        return medicineId;
    }

    public String getMedicineCode() {
        return medicineCode.get();
    }

    public void setMedicineCode(String v) {
        medicineCode.set(v);
    }

    public StringProperty medicineCodeProperty() {
        return medicineCode;
    }

    public String getMedicineName() {
        return medicineName.get();
    }

    public void setMedicineName(String v) {
        medicineName.set(v);
    }

    public StringProperty medicineNameProperty() {
        return medicineName;
    }

    public String getCategory() {
        return category.get();
    }

    public void setCategory(String v) {
        category.set(v);
    }

    public StringProperty categoryProperty() {
        return category;
    }

    public String getBrand() {
        return brand.get();
    }

    public void setBrand(String v) {
        brand.set(v);
    }

    public StringProperty brandProperty() {
        return brand;
    }

    public String getActiveIngredients() {
        return activeIngredients.get();
    }

    public void setActiveIngredients(String v) {
        activeIngredients.set(v);
    }

    public StringProperty activeIngredientsProperty() {
        return activeIngredients;
    }

    public String getUnit() {
        return unit.get();
    }

    public void setUnit(String v) {
        unit.set(v);
    }

    public StringProperty unitProperty() {
        return unit;
    }

    public double getImportPrice() {
        return importPrice.get();
    }

    public void setImportPrice(double v) {
        importPrice.set(v);
    }

    public DoubleProperty importPriceProperty() {
        return importPrice;
    }

    public double getSellingPrice() {
        return sellingPrice.get();
    }

    public void setSellingPrice(double v) {
        sellingPrice.set(v);
    }

    public DoubleProperty sellingPriceProperty() {
        return sellingPrice;
    }

    public int getMinStockLevel() {
        return minStockLevel.get();
    }

    public void setMinStockLevel(int v) {
        minStockLevel.set(v);
    }

    public IntegerProperty minStockLevelProperty() {
        return minStockLevel;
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

    public boolean isPrescriptionRequired() {
        return prescriptionRequired.get();
    }

    public void setPrescriptionRequired(boolean v) {
        prescriptionRequired.set(v);
    }

    public BooleanProperty prescriptionRequiredProperty() {
        return prescriptionRequired;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String v) {
        status.set(v);
    }

    public StringProperty statusProperty() {
        return status;
    }

    public int getStockQty() {
        return stockQty.get();
    }

    public void setStockQty(int v) {
        stockQty.set(v);
    }

    public IntegerProperty stockQtyProperty() {
        return stockQty;
    }
}
