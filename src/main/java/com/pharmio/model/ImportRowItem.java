package com.pharmio.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * UI ViewModel representing a staged batch row when creating an Import Receipt (Manual or Excel).
 */
public class ImportRowItem {
  private final StringProperty productType = new SimpleStringProperty();
  private final IntegerProperty productId = new SimpleIntegerProperty();
  private final StringProperty productCode = new SimpleStringProperty();
  private final StringProperty productName = new SimpleStringProperty();
  private final StringProperty unit = new SimpleStringProperty();
  private final StringProperty batchNumber = new SimpleStringProperty();
  private final ObjectProperty<LocalDate> mfgDate = new SimpleObjectProperty<>();
  private final ObjectProperty<LocalDate> expiryDate = new SimpleObjectProperty<>();
  private final IntegerProperty quantity = new SimpleIntegerProperty();
  private final DoubleProperty unitPrice = new SimpleDoubleProperty();
  private final DoubleProperty lineTotal = new SimpleDoubleProperty();
  private final StringProperty validationError = new SimpleStringProperty("");
  private final IntegerProperty excelRowNumber = new SimpleIntegerProperty(0);

  public ImportRowItem(
      String productType,
      int productId,
      String productCode,
      String productName,
      String unit,
      String batchNumber,
      LocalDate mfgDate,
      LocalDate expiryDate,
      int quantity,
      double unitPrice,
      String validationError,
      int excelRowNumber) {
    this.productType.set(productType != null ? productType : "");
    this.productId.set(productId);
    this.productCode.set(productCode != null ? productCode : "");
    this.productName.set(productName != null ? productName : "");
    this.unit.set(unit != null ? unit : "");
    this.batchNumber.set(batchNumber != null ? batchNumber : "");
    this.mfgDate.set(mfgDate);
    this.expiryDate.set(expiryDate);
    this.quantity.set(quantity);
    this.unitPrice.set(unitPrice);
    this.lineTotal.set(Math.max(0, quantity) * Math.max(0.0, unitPrice));
    this.validationError.set(validationError != null ? validationError : "");
    this.excelRowNumber.set(excelRowNumber);
  }

  public boolean isValid() {
    return validationError.get() == null || validationError.get().isBlank();
  }

  public BigDecimal getLineTotalDecimal() {
    return BigDecimal.valueOf(Math.max(0, quantity.get()))
        .multiply(BigDecimal.valueOf(Math.max(0.0, unitPrice.get())));
  }

  public String getProductType() {
    return productType.get();
  }

  public StringProperty productTypeProperty() {
    return productType;
  }

  public int getProductId() {
    return productId.get();
  }

  public IntegerProperty productIdProperty() {
    return productId;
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

  public LocalDate getMfgDate() {
    return mfgDate.get();
  }

  public ObjectProperty<LocalDate> mfgDateProperty() {
    return mfgDate;
  }

  public LocalDate getExpiryDate() {
    return expiryDate.get();
  }

  public ObjectProperty<LocalDate> expiryDateProperty() {
    return expiryDate;
  }

  public int getQuantity() {
    return quantity.get();
  }

  public IntegerProperty quantityProperty() {
    return quantity;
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

  public String getValidationError() {
    return validationError.get();
  }

  public void setValidationError(String error) {
    this.validationError.set(error != null ? error : "");
  }

  public StringProperty validationErrorProperty() {
    return validationError;
  }

  public int getExcelRowNumber() {
    return excelRowNumber.get();
  }

  public IntegerProperty excelRowNumberProperty() {
    return excelRowNumber;
  }
}
