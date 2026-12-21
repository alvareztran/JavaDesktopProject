package com.pharmio.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * UI ViewModel for displaying StocktakeDetail rows joined with Batch and product info.
 */
public class StocktakeDetailView {
    private final IntegerProperty stocktakeDetailId = new SimpleIntegerProperty();
    private final IntegerProperty stocktakeId = new SimpleIntegerProperty();
    private final IntegerProperty batchId = new SimpleIntegerProperty();
    private final StringProperty productType = new SimpleStringProperty();
    private final StringProperty productCode = new SimpleStringProperty();
    private final StringProperty productName = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final StringProperty batchNumber = new SimpleStringProperty();
    private final StringProperty expiryDate = new SimpleStringProperty();
    private final IntegerProperty systemQty = new SimpleIntegerProperty();
    private final IntegerProperty physicalQty = new SimpleIntegerProperty();
    private final IntegerProperty discrepancyQty = new SimpleIntegerProperty();
    private final StringProperty adjustmentReason = new SimpleStringProperty();
    private final StringProperty imageUrl = new SimpleStringProperty();

    public StocktakeDetailView(int stocktakeDetailId, int stocktakeId, int batchId,
                               String productType, String productCode, String productName,
                               String unit, String batchNumber, String expiryDate,
                               int systemQty, int physicalQty, int discrepancyQty,
                               String adjustmentReason, String imageUrl) {
        this.stocktakeDetailId.set(stocktakeDetailId);
        this.stocktakeId.set(stocktakeId);
        this.batchId.set(batchId);
        this.productType.set(productType);
        this.productCode.set(productCode);
        this.productName.set(productName);
        this.unit.set(unit);
        this.batchNumber.set(batchNumber);
        this.expiryDate.set(expiryDate);
        this.systemQty.set(systemQty);
        this.physicalQty.set(physicalQty);
        this.discrepancyQty.set(discrepancyQty);
        this.adjustmentReason.set(adjustmentReason != null ? adjustmentReason : "");
        this.imageUrl.set(imageUrl != null ? imageUrl : "");
    }

    public int getStocktakeDetailId() { return stocktakeDetailId.get(); }
    public IntegerProperty stocktakeDetailIdProperty() { return stocktakeDetailId; }

    public int getStocktakeId() { return stocktakeId.get(); }
    public IntegerProperty stocktakeIdProperty() { return stocktakeId; }

    public int getBatchId() { return batchId.get(); }
    public IntegerProperty batchIdProperty() { return batchId; }

    public String getProductType() { return productType.get(); }
    public StringProperty productTypeProperty() { return productType; }

    public String getProductCode() { return productCode.get(); }
    public StringProperty productCodeProperty() { return productCode; }

    public String getProductName() { return productName.get(); }
    public StringProperty productNameProperty() { return productName; }

    public String getUnit() { return unit.get(); }
    public StringProperty unitProperty() { return unit; }

    public String getBatchNumber() { return batchNumber.get(); }
    public StringProperty batchNumberProperty() { return batchNumber; }

    public String getExpiryDate() { return expiryDate.get(); }
    public StringProperty expiryDateProperty() { return expiryDate; }

    public int getSystemQty() { return systemQty.get(); }
    public IntegerProperty systemQtyProperty() { return systemQty; }

    public int getPhysicalQty() { return physicalQty.get(); }
    public IntegerProperty physicalQtyProperty() { return physicalQty; }

    public int getDiscrepancyQty() { return discrepancyQty.get(); }
    public IntegerProperty discrepancyQtyProperty() { return discrepancyQty; }

    public String getAdjustmentReason() { return adjustmentReason.get(); }
    public StringProperty adjustmentReasonProperty() { return adjustmentReason; }

    public String getImageUrl() { return imageUrl.get(); }
    public StringProperty imageUrlProperty() { return imageUrl; }
}
