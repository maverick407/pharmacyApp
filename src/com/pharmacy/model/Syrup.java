package com.pharmacy.model;

import java.math.BigDecimal;

public class Syrup extends Medicine {
    
    private int volumeMl;
    private String concentration;

    public Syrup(int medicineId, String medicineCode, String brandName, int categoryId, BigDecimal unitPrice) {
        super(medicineId, medicineCode, brandName, categoryId, unitPrice);
    }

    public int getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(int volumeMl) {
        this.volumeMl = volumeMl;
    }

    public String getConcentration() {
        return concentration;
    }

    public void setConcentration(String concentration) {
        this.concentration = concentration;
    }

    @Override
    public String getForm() {
        return "Syrup";
    }

}
