package com.pharmio.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** UI ViewModel for an editable counting row when performing a Stocktake session. */
public class StocktakeRowItem {
  private final IntegerProperty batchId = new SimpleIntegerProperty();
  private final StringProperty productType = new SimpleStringProperty();
  private final StringProperty productCode = new SimpleStringProperty();
  private final StringProperty productName = new SimpleStringProperty();
  private final StringProperty unit = new SimpleStringProperty();
  private final StringProperty batchNumber = new SimpleStringProperty();
  private final StringProperty expiryDateStr = new SimpleStringProperty();
  private final IntegerProperty systemQty = new SimpleIntegerProperty();
  private final IntegerProperty physicalQty = new SimpleIntegerProperty();
  private final IntegerProperty discrepancyQty = new SimpleIntegerProperty();
  private final StringProperty adjustmentReason = new SimpleStringProperty("");
  private final StringProperty imageUrl = new SimpleStringProperty("");

  public StocktakeRowItem(BatchAlertView batch) {
    this.batchId.set(batch.getBatchId());
    this.productType.set(batch.getProductType());
    this.productCode.set(batch.getProductCode());
    this.productName.set(batch.getProductName());
    this.unit.set(batch.getUnit());
    this.batchNumber.set(batch.getBatchNumber());
    this.expiryDateStr.set(batch.getExpiryDateStr());
    this.systemQty.set(batch.getQuantityInStock());
    this.physicalQty.set(batch.getQuantityInStock());
    this.discrepancyQty.set(0);

    this.physicalQty.addListener((obs, oldVal, newVal) -> {
      int phys = newVal == null ? 0 : newVal.intValue();
      int diff = phys - systemQty.get();
      this.discrepancyQty.set(diff);
      if (diff == 0) {
        this.adjustmentReason.set("");
      }
    });
  }

  public int getBatchId() {
    return batchId.get();
  }

  public IntegerProperty batchIdProperty() {
    return batchId;
  }

  public String getProductType() {
    return productType.get();
  }

  public StringProperty productTypeProperty() {
    return productType;
  }

  public String getProductCode() {
    return productCode.get();
  }

  public StringProperty productCodeProperty() {
    return productCode;
  }

  public String getProductName() {
    return productName.get();
  }

  public StringProperty productNameProperty() {
    return productName;
  }

  public String getUnit() {
    return unit.get();
  }

  public StringProperty unitProperty() {
    return unit;
  }

  public String getBatchNumber() {
    return batchNumber.get();
  }

  public StringProperty batchNumberProperty() {
    return batchNumber;
  }

  public String getExpiryDateStr() {
    return expiryDateStr.get();
  }

  public StringProperty expiryDateStrProperty() {
    return expiryDateStr;
  }

  public int getSystemQty() {
    return systemQty.get();
  }

  public IntegerProperty systemQtyProperty() {
    return systemQty;
  }

  public int getPhysicalQty() {
    return physicalQty.get();
  }

  public void setPhysicalQty(int qty) {
    this.physicalQty.set(qty);
  }

  public IntegerProperty physicalQtyProperty() {
    return physicalQty;
  }

  public int getDiscrepancyQty() {
    return discrepancyQty.get();
  }

  public IntegerProperty discrepancyQtyProperty() {
    return discrepancyQty;
  }

  public String getAdjustmentReason() {
    return adjustmentReason.get();
  }

  public void setAdjustmentReason(String reason) {
    this.adjustmentReason.set(reason != null ? reason : "");
  }

  public StringProperty adjustmentReasonProperty() {
    return adjustmentReason;
  }

  public String getImageUrl() {
    return imageUrl.get();
  }

  public void setImageUrl(String url) {
    this.imageUrl.set(url != null ? url : "");
  }

  public StringProperty imageUrlProperty() {
    return imageUrl;
  }
}
