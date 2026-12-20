package com.pharmio.model.entity;

public class PrescriptionDetail {
    private int prescriptionDetailId;
    private int prescriptionId;
    private int medicineId;
    private int prescribedQuantity;
    private String dosage;
    private String usageInstruction;
    private String duration;

    public PrescriptionDetail() {}

    public int getPrescriptionDetailId() { return prescriptionDetailId; }
    public void setPrescriptionDetailId(int prescriptionDetailId) { this.prescriptionDetailId = prescriptionDetailId; }
    public int getPrescriptionId() { return prescriptionId; }
    public void setPrescriptionId(int prescriptionId) { this.prescriptionId = prescriptionId; }
    public int getMedicineId() { return medicineId; }
    public void setMedicineId(int medicineId) { this.medicineId = medicineId; }
    public int getPrescribedQuantity() { return prescribedQuantity; }
    public void setPrescribedQuantity(int prescribedQuantity) { this.prescribedQuantity = prescribedQuantity; }
    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }
    public String getUsageInstruction() { return usageInstruction; }
    public void setUsageInstruction(String usageInstruction) { this.usageInstruction = usageInstruction; }
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
}
