package com.pharmio.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** UI ViewModel for displaying ImportReceipt records in the Warehouse Import History table. */
public class ImportReceiptView {
  private final IntegerProperty importId = new SimpleIntegerProperty();
  private final StringProperty importCode = new SimpleStringProperty();
  private final StringProperty importDate = new SimpleStringProperty();
  private final IntegerProperty supplierId = new SimpleIntegerProperty();
  private final StringProperty supplierName = new SimpleStringProperty();
  private final StringProperty staffName = new SimpleStringProperty();
  private final StringProperty importSource = new SimpleStringProperty();
  private final DoubleProperty totalAmount = new SimpleDoubleProperty();
  private final StringProperty status = new SimpleStringProperty();
  private final StringProperty notes = new SimpleStringProperty();
  private final IntegerProperty itemCount = new SimpleIntegerProperty();
  private final IntegerProperty totalUnits = new SimpleIntegerProperty();

  public ImportReceiptView(
      int importId,
      String importCode,
      String importDate,
      int supplierId,
      String supplierName,
      String staffName,
      String importSource,
      double totalAmount,
      String status,
      String notes,
      int itemCount,
      int totalUnits) {
    this.importId.set(importId);
    this.importCode.set(importCode);
    this.importDate.set(importDate);
    this.supplierId.set(supplierId);
    this.supplierName.set(supplierName);
    this.staffName.set(staffName);
    this.importSource.set(importSource);
    this.totalAmount.set(totalAmount);
    this.status.set(status);
    this.notes.set(notes != null ? notes : "");
    this.itemCount.set(itemCount);
    this.totalUnits.set(totalUnits);
  }

  public int getImportId() {
    return importId.get();
  }

  public IntegerProperty importIdProperty() {
    return importId;
  }

  public String getImportCode() {
    return importCode.get();
  }

  public StringProperty importCodeProperty() {
    return importCode;
  }

  public String getImportDate() {
    return importDate.get();
  }

  public StringProperty importDateProperty() {
    return importDate;
  }

  public int getSupplierId() {
    return supplierId.get();
  }

  public IntegerProperty supplierIdProperty() {
    return supplierId;
  }

  public String getSupplierName() {
    return supplierName.get();
  }

  public StringProperty supplierNameProperty() {
    return supplierName;
  }

  public String getStaffName() {
    return staffName.get();
  }

  public StringProperty staffNameProperty() {
    return staffName;
  }

  public String getImportSource() {
    return importSource.get();
  }

  public StringProperty importSourceProperty() {
    return importSource;
  }

  public double getTotalAmount() {
    return totalAmount.get();
  }

  public DoubleProperty totalAmountProperty() {
    return totalAmount;
  }

  public String getStatus() {
    return status.get();
  }

  public StringProperty statusProperty() {
    return status;
  }

  public String getNotes() {
    return notes.get();
  }

  public StringProperty notesProperty() {
    return notes;
  }

  public int getItemCount() {
    return itemCount.get();
  }

  public IntegerProperty itemCountProperty() {
    return itemCount;
  }

  public int getTotalUnits() {
    return totalUnits.get();
  }

  public IntegerProperty totalUnitsProperty() {
    return totalUnits;
  }
}
