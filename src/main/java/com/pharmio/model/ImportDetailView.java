package com.pharmio.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** UI ViewModel for displaying ImportDetail lines joined with Batch and product info. */
public class ImportDetailView {
  private final IntegerProperty importDetailId = new SimpleIntegerProperty();
  private final IntegerProperty importId = new SimpleIntegerProperty();
  private final IntegerProperty batchId = new SimpleIntegerProperty();
  private final StringProperty productType = new SimpleStringProperty();
  private final StringProperty productCode = new SimpleStringProperty();
  private final StringProperty productName = new SimpleStringProperty();
  private final StringProperty categoryName = new SimpleStringProperty();
  private final StringProperty unit = new SimpleStringProperty();
  private final StringProperty batchNumber = new SimpleStringProperty();
  private final StringProperty mfgDate = new SimpleStringProperty();
  private final StringProperty expiryDate = new SimpleStringProperty();
  private final IntegerProperty quantityImported = new SimpleIntegerProperty();
  private final DoubleProperty unitPrice = new SimpleDoubleProperty();
  private final DoubleProperty lineTotal = new SimpleDoubleProperty();
  private final IntegerProperty currentStock = new SimpleIntegerProperty();
  private final StringProperty batchStatus = new SimpleStringProperty();

  public ImportDetailView(
      int importDetailId,
      int importId,
      int batchId,
      String productType,
      String productCode,
      String productName,
      String categoryName,
      String unit,
      String batchNumber,
      String mfgDate,
      String expiryDate,
      int quantityImported,
      double unitPrice,
      double lineTotal,
      int currentStock,
      String batchStatus) {
    this.importDetailId.set(importDetailId);
    this.importId.set(importId);
    this.batchId.set(batchId);
    this.productType.set(productType);
    this.productCode.set(productCode);
    this.productName.set(productName);
    this.categoryName.set(categoryName);
    this.unit.set(unit);
    this.batchNumber.set(batchNumber);
    this.mfgDate.set(mfgDate);
    this.expiryDate.set(expiryDate);
    this.quantityImported.set(quantityImported);
    this.unitPrice.set(unitPrice);
    this.lineTotal.set(lineTotal);
    this.currentStock.set(currentStock);
    this.batchStatus.set(batchStatus);
  }

  public int getImportDetailId() {
    return importDetailId.get();
  }

  public IntegerProperty importDetailIdProperty() {
    return importDetailId;
  }

  public int getImportId() {
    return importId.get();
  }

  public IntegerProperty importIdProperty() {
    return importId;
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

  public String getCategoryName() {
    return categoryName.get();
  }

  public StringProperty categoryNameProperty() {
    return categoryName;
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

  public String getMfgDate() {
    return mfgDate.get();
  }

  public StringProperty mfgDateProperty() {
    return mfgDate;
  }

  public String getExpiryDate() {
    return expiryDate.get();
  }

  public StringProperty expiryDateProperty() {
    return expiryDate;
  }

  public int getQuantityImported() {
    return quantityImported.get();
  }

  public IntegerProperty quantityImportedProperty() {
    return quantityImported;
  }

  public double getUnitPrice() {
    return unitPrice.get();
  }

  public DoubleProperty unitPriceProperty() {
    return unitPrice;
  }

  public double getLineTotal() {
    return lineTotal.get();
  }

  public DoubleProperty lineTotalProperty() {
    return lineTotal;
  }

  public int getCurrentStock() {
    return currentStock.get();
  }

  public IntegerProperty currentStockProperty() {
    return currentStock;
  }

  public String getBatchStatus() {
    return batchStatus.get();
  }

  public StringProperty batchStatusProperty() {
    return batchStatus;
  }
}
