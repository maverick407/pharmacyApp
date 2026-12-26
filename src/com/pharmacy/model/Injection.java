package com.pharmacy.model;

import java.math.BigDecimal;

public class Injection extends Medicine {
    
    private BigDecimal dosageMl;
    private String route;

    public Injection(int medicineId, String medicineCode, String brandName, int categoryId, BigDecimal unitPrice) {
        super(medicineId, medicineCode, brandName, categoryId, unitPrice);
    }

    public BigDecimal getDosageMl() {
        return dosageMl;
    }

    public void setDosageMl(BigDecimal dosageMl) {
        this.dosageMl = dosageMl;
    }

    public String getRoute() {
        return route;
    }

    public void setRoute(String route) {
        this.route = route;
    }

    @Override
    public String getForm() {
        return "Injection";
    }

}
