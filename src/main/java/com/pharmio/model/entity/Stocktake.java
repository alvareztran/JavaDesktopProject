package com.pharmio.model.entity;

import java.time.LocalDateTime;

public class Stocktake {
    private int stocktakeId;
    private int staffId;
    private String stocktakeCode;
    private LocalDateTime stocktakeDate;
    private String status;
    private String notes;

    public Stocktake() {
    }

    public int getStocktakeId() {
        return stocktakeId;
    }

    public void setStocktakeId(int stocktakeId) {
        this.stocktakeId = stocktakeId;
    }

    public int getStaffId() {
        return staffId;
    }

    public void setStaffId(int staffId) {
        this.staffId = staffId;
    }

    public String getStocktakeCode() {
        return stocktakeCode;
    }

    public void setStocktakeCode(String stocktakeCode) {
        this.stocktakeCode = stocktakeCode;
    }

    public LocalDateTime getStocktakeDate() {
        return stocktakeDate;
    }

    public void setStocktakeDate(LocalDateTime stocktakeDate) {
        this.stocktakeDate = stocktakeDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
