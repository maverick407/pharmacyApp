package com.pharmacy.model;

import java.math.BigDecimal;

public abstract class Medicine {

    private int medicineId, categoryId, reorderLevel;
    private String medicineCode, brandName, genericName, strength, manufacturer;
    private BigDecimal unitPrice;
    private boolean requiresPrescription;
    private boolean active = true;

    protected Medicine(int medicineId, String medicineCode, String brandName,
            int categoryId, BigDecimal unitPrice) {
        this.medicineId = medicineId;
        setMedicineCode(medicineCode);
        setBrandName(brandName);
        this.categoryId = categoryId;
        setUnitPrice(unitPrice);
    }

    public abstract String getForm();

    private static String required(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new com.pharmacy.exception.InvalidInputException(field + " is required.");
        }
        return value.trim();
    }

    public void setMedicineCode(String code) {
        medicineCode = required(code, "Medicine code");
    }

    public void setBrandName(String name) {
        brandName = required(name, "Brand name");
    }

    public void setUnitPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new com.pharmacy.exception.InvalidInputException("Unit price must be greater than 0.");
        }
        unitPrice = price;
    }

    public void setReorderLevel(int level) {
        if (level < 0) {
            throw new com.pharmacy.exception.InvalidInputException("Reorder level cannot be negative.");
        }
        reorderLevel = level;
    }

    public void setCategoryId(int id) {
        categoryId = id;
    }

    public void setGenericName(String name) {
        genericName = name;
    }

    public void setStrength(String value) {
        strength = value;
    }

    public void setManufacturer(String value) {
        manufacturer = value;
    }

    public void setRequiresPrescription(boolean value) {
        requiresPrescription = value;
    }

    public void setActive(boolean value) {
        active = value;
    }

    public int getMedicineId() {
        return medicineId;
    }

    public String getMedicineCode() {
        return medicineCode;
    }

    public String getBrandName() {
        return brandName;
    }

    public String getGenericName() {
        return genericName;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getStrength() {
        return strength;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public boolean isRequiresPrescription() {
        return requiresPrescription;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Medicine && medicineCode.equalsIgnoreCase(((Medicine) o).medicineCode);
    }

    @Override
    public int hashCode() {
        return medicineCode.toUpperCase().hashCode();
    }

    @Override
    public String toString() {
        return brandName + " (" + getForm() + ")";
    }
}
