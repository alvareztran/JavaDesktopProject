package com.pharmio.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.time.LocalDate;

/**
 * UI ViewModel for Batch inventory, expiration alerts, and Stocktake batch selection.
 */
public class BatchAlertView {
    private final IntegerProperty batchId = new SimpleIntegerProperty();
    private final StringProperty productType = new SimpleStringProperty();
    private final IntegerProperty productId = new SimpleIntegerProperty();
    private final StringProperty productCode = new SimpleStringProperty();
    private final StringProperty productName = new SimpleStringProperty();
    private final StringProperty categoryName = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final StringProperty batchNumber = new SimpleStringProperty();
    private final LocalDate mfgDate;
    private final LocalDate expiryDate;
    private final StringProperty mfgDateStr = new SimpleStringProperty();
    private final StringProperty expiryDateStr = new SimpleStringProperty();
    private final IntegerProperty quantityInStock = new SimpleIntegerProperty();
    private final IntegerProperty minStockLevel = new SimpleIntegerProperty();
    private final StringProperty batchStatus = new SimpleStringProperty();
    private final LongProperty daysToExpiry = new SimpleLongProperty();
    private final StringProperty alertLevel = new SimpleStringProperty();

    public BatchAlertView(int batchId, String productType, int productId,
                          String productCode, String productName, String categoryName,
                          String unit, String batchNumber, LocalDate mfgDate, LocalDate expiryDate,
                          int quantityInStock, int minStockLevel, String batchStatus,
                          long daysToExpiry, String alertLevel) {
        this.batchId.set(batchId);
        this.productType.set(productType);
        this.productId.set(productId);
        this.productCode.set(productCode);
        this.productName.set(productName);
        this.categoryName.set(categoryName);
        this.unit.set(unit);
        this.batchNumber.set(batchNumber);
        this.mfgDate = mfgDate;
        this.expiryDate = expiryDate;
        this.mfgDateStr.set(mfgDate != null ? mfgDate.toString() : "");
        this.expiryDateStr.set(expiryDate != null ? expiryDate.toString() : "");
        this.quantityInStock.set(quantityInStock);
        this.minStockLevel.set(minStockLevel);
        this.batchStatus.set(batchStatus);
        this.daysToExpiry.set(daysToExpiry);
        this.alertLevel.set(alertLevel);
    }

    public int getBatchId() { return batchId.get(); }
    public IntegerProperty batchIdProperty() { return batchId; }

    public String getProductType() { return productType.get(); }
    public StringProperty productTypeProperty() { return productType; }

    public int getProductId() { return productId.get(); }
    public IntegerProperty productIdProperty() { return productId; }

    public String getProductCode() { return productCode.get(); }
    public StringProperty productCodeProperty() { return productCode; }

    public String getProductName() { return productName.get(); }
    public StringProperty productNameProperty() { return productName; }

    public String getCategoryName() { return categoryName.get(); }
    public StringProperty categoryNameProperty() { return categoryName; }

    public String getUnit() { return unit.get(); }
    public StringProperty unitProperty() { return unit; }

    public String getBatchNumber() { return batchNumber.get(); }
    public StringProperty batchNumberProperty() { return batchNumber; }

    public LocalDate getMfgDate() { return mfgDate; }
    public LocalDate getExpiryDate() { return expiryDate; }

    public String getMfgDateStr() { return mfgDateStr.get(); }
    public StringProperty mfgDateStrProperty() { return mfgDateStr; }

    public String getExpiryDateStr() { return expiryDateStr.get(); }
    public StringProperty expiryDateStrProperty() { return expiryDateStr; }

    public int getQuantityInStock() { return quantityInStock.get(); }
    public IntegerProperty quantityInStockProperty() { return quantityInStock; }

    public int getMinStockLevel() { return minStockLevel.get(); }
    public IntegerProperty minStockLevelProperty() { return minStockLevel; }

    public String getBatchStatus() { return batchStatus.get(); }
    public StringProperty batchStatusProperty() { return batchStatus; }

    public long getDaysToExpiry() { return daysToExpiry.get(); }
    public LongProperty daysToExpiryProperty() { return daysToExpiry; }

    public String getAlertLevel() { return alertLevel.get(); }
    public StringProperty alertLevelProperty() { return alertLevel; }

    public String getDisplayText() {
        return batchNumber.get() + " | " + productCode.get() + " - " + productName.get()
                + " (Qty: " + quantityInStock.get() + ", Exp: " + expiryDateStr.get() + ")";
    }

    @Override
    public String toString() {
        return getDisplayText();
    }
}
