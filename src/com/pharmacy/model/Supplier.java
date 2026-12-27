package com.pharmacy.model;

public class Supplier {

    private int supplierId;
    private String supplierName, contactPerson, phone, email, address;
    private boolean active = true;

    public Supplier(int supplierId, String supplierName, String contactPerson,
            String phone, String email, String address) {
        this.supplierId = supplierId;
        setSupplierName(supplierName);
        this.contactPerson = contactPerson;
        setPhone(phone);
        setEmail(email);
        this.address = address;
    }

    public void setSupplierName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new com.pharmacy.exception.InvalidInputException("Supplier name is required.");
        }
        supplierName = name.trim();
    }

    public void setPhone(String value) {
        if (value == null || !value.trim().matches("0\\d{9}")) {
            throw new com.pharmacy.exception.InvalidInputException("Phone must be 10 digits starting with 0.");
        }
        phone = value.trim();
    }

    public void setEmail(String value) {
        String v = value == null ? "" : value.trim();
        if (!v.isEmpty() && !v.matches("[\\w.+-]+@[\\w-]+\\.[\\w.]+")) {
            throw new com.pharmacy.exception.InvalidInputException("Email format is invalid.");
        }
        email = v;
    }

    public void setContactPerson(String value) {
        contactPerson = value;
    }

    public void setAddress(String value) {
        address = value;
    }

    public void setActive(boolean value) {
        active = value;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public String toString() {
        return supplierName;
    }
}
