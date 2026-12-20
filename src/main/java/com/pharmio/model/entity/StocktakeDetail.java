package com.pharmio.model.entity;

public class StocktakeDetail {
    private int stocktakeDetailId;
    private int stocktakeId;
    private int batchId;
    private int systemQty;
    private int physicalQty;
    private int discrepancyQty;
    private String adjustmentReason;
    private String imageUrl;

    public StocktakeDetail() {
    }

    public int getStocktakeDetailId() {
        return stocktakeDetailId;
    }

    public void setStocktakeDetailId(int stocktakeDetailId) {
        this.stocktakeDetailId = stocktakeDetailId;
    }

    public int getStocktakeId() {
        return stocktakeId;
    }

    public void setStocktakeId(int stocktakeId) {
        this.stocktakeId = stocktakeId;
    }

    public int getBatchId() {
        return batchId;
    }

    public void setBatchId(int batchId) {
        this.batchId = batchId;
    }

    public int getSystemQty() {
        return systemQty;
    }

    public void setSystemQty(int systemQty) {
        this.systemQty = systemQty;
    }

    public int getPhysicalQty() {
        return physicalQty;
    }

    public void setPhysicalQty(int physicalQty) {
        this.physicalQty = physicalQty;
    }

    public int getDiscrepancyQty() {
        return discrepancyQty;
    }

    public void setDiscrepancyQty(int discrepancyQty) {
        this.discrepancyQty = discrepancyQty;
    }

    public String getAdjustmentReason() {
        return adjustmentReason;
    }

    public void setAdjustmentReason(String adjustmentReason) {
        this.adjustmentReason = adjustmentReason;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
