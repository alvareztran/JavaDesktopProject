package com.pharmio.model.sales;

import java.time.LocalDate;

/**
 * Holds doctor prescription details when dispensing prescription drugs (Rx).
 */
public class PrescriptionFormData {
    private String prescriptionCode;
    private String doctorName;
    private String clinicName;
    private String diagnosis;
    private LocalDate prescriptionDate;
    private String notes;

    public PrescriptionFormData() {
        this.prescriptionDate = LocalDate.now();
    }

    public PrescriptionFormData(String prescriptionCode, String doctorName, String clinicName,
                                String diagnosis, LocalDate prescriptionDate, String notes) {
        this.prescriptionCode = prescriptionCode;
        this.doctorName = doctorName;
        this.clinicName = clinicName;
        this.diagnosis = diagnosis;
        this.prescriptionDate = prescriptionDate != null ? prescriptionDate : LocalDate.now();
        this.notes = notes;
    }

    public String getPrescriptionCode() {
        return prescriptionCode;
    }

    public void setPrescriptionCode(String prescriptionCode) {
        this.prescriptionCode = prescriptionCode;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getClinicName() {
        return clinicName;
    }

    public void setClinicName(String clinicName) {
        this.clinicName = clinicName;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public LocalDate getPrescriptionDate() {
        return prescriptionDate;
    }

    public void setPrescriptionDate(LocalDate prescriptionDate) {
        this.prescriptionDate = prescriptionDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isComplete() {
        return prescriptionCode != null && !prescriptionCode.isBlank()
                && doctorName != null && !doctorName.isBlank()
                && prescriptionDate != null;
    }
}
