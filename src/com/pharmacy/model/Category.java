package com.pharmacy.model;

public class Category {

    private int categoryId;
    private String categoryName;
    private String description;
    private boolean active = true;

    public Category(int categoryId, String categoryName, String description) {
        this.categoryId = categoryId;
        setCategoryName(categoryName);
        this.description = description;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public void setCategoryName(String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            throw new com.pharmacy.exception.InvalidInputException("Category name is required.");
        }
        this.categoryName = categoryName.trim();
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return categoryName;
    }
}
