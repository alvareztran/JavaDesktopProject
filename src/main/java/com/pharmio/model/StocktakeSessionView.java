package com.pharmio.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** UI ViewModel representing a Stocktake session header in Reconcile and History views. */
public class StocktakeSessionView {
  private final IntegerProperty stocktakeId = new SimpleIntegerProperty();
  private final StringProperty stocktakeCode = new SimpleStringProperty();
  private final StringProperty stocktakeDate = new SimpleStringProperty();
  private final IntegerProperty staffId = new SimpleIntegerProperty();
  private final StringProperty staffName = new SimpleStringProperty();
  private final StringProperty status = new SimpleStringProperty();
  private final StringProperty notes = new SimpleStringProperty();
  private final IntegerProperty totalBatches = new SimpleIntegerProperty();
  private final IntegerProperty discrepancyLines = new SimpleIntegerProperty();
  private final IntegerProperty netVariance = new SimpleIntegerProperty();

  public StocktakeSessionView(
      int stocktakeId,
      String stocktakeCode,
      String stocktakeDate,
      int staffId,
      String staffName,
      String status,
      String notes,
      int totalBatches,
      int discrepancyLines,
      int netVariance) {
    this.stocktakeId.set(stocktakeId);
    this.stocktakeCode.set(stocktakeCode);
    this.stocktakeDate.set(stocktakeDate);
    this.staffId.set(staffId);
    this.staffName.set(staffName);
    this.status.set(status);
    this.notes.set(notes != null ? notes : "");
    this.totalBatches.set(totalBatches);
    this.discrepancyLines.set(discrepancyLines);
    this.netVariance.set(netVariance);
  }

  public int getStocktakeId() {
    return stocktakeId.get();
  }

  public IntegerProperty stocktakeIdProperty() {
    return stocktakeId;
  }

  public String getStocktakeCode() {
    return stocktakeCode.get();
  }

  public StringProperty stocktakeCodeProperty() {
    return stocktakeCode;
  }

  public String getStocktakeDate() {
    return stocktakeDate.get();
  }

  public StringProperty stocktakeDateProperty() {
    return stocktakeDate;
  }

  public int getStaffId() {
    return staffId.get();
  }

  public IntegerProperty staffIdProperty() {
    return staffId;
  }

  public String getStaffName() {
    return staffName.get();
  }

  public StringProperty staffNameProperty() {
    return staffName;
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

  public int getTotalBatches() {
    return totalBatches.get();
  }

  public IntegerProperty totalBatchesProperty() {
    return totalBatches;
  }

  public int getDiscrepancyLines() {
    return discrepancyLines.get();
  }

  public IntegerProperty discrepancyLinesProperty() {
    return discrepancyLines;
  }

  public int getNetVariance() {
    return netVariance.get();
  }

  public IntegerProperty netVarianceProperty() {
    return netVariance;
  }
}
