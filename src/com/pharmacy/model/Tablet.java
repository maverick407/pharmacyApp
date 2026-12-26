package com.pharmacy.model;

import java.math.BigDecimal;

public class Tablet extends Medicine {

    private int mgPerTablet;
    private String coatingType;

    public Tablet(int medicineId, String medicineCode, String brandName, int categoryId, BigDecimal unitPrice) {
        super(medicineId, medicineCode, brandName, categoryId, unitPrice);
    }

    public int getMgPerTablet() {
        return mgPerTablet;
    }

    public void setMgPerTablet(int mgPerTablet) {
        this.mgPerTablet = mgPerTablet;
    }

    public String getCoatingType() {
        return coatingType;
    }

    public void setCoatingType(String coatingType) {
        this.coatingType = coatingType;
    }

    @Override
    public String getForm() {
        return "Tablet";
    }
}
