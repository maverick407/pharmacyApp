package com.pharmacy.model;

import java.math.BigDecimal;

public class GeneralMedicine extends Medicine {

    private final String form;

    public GeneralMedicine(int medicineId, String medicineCode, String brandName, int categoryId, BigDecimal unitPrice, String form) {
        super(medicineId, medicineCode, brandName, categoryId, unitPrice);
        this.form = form;
    }

    @Override
    public String getForm() {
        return form;
    }

}
