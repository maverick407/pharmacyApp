package com.pharmacy.service;

import java.util.ArrayList;
import java.util.List;
import com.pharmacy.model.Category;

public class CategoryService {

    private final List<Category> categories = new ArrayList<>();

    public void add(Category category) {
        checkDuplicate(category.getCategoryId(), category.getCategoryName());
        categories.add(category);
    }

    public void update(int id, String name, String description) {
        Category c = findById(id);
        checkDuplicate(id, name);
        c.setCategoryName(name);
        c.setDescription(description);
    }

    public void setActive(int id, boolean active) {
        findById(id).setActive(active);
    }

    public List<Category> findActive() {
        List<Category> result = new ArrayList<>();
        for (Category c : categories) {
            if (c.isActive()) {
                result.add(c);
            }
        }
        return result;
    }

    private Category findById(int id) {
        for (Category c : categories) {
            if (c.getCategoryId() == id) {
                return c;
            }
        }
        throw new IllegalArgumentException("Category not found.");
    }

    private void checkDuplicate(int id, String name) {
        for (Category c : categories) {
            if (c.getCategoryId() != id && c.getCategoryName().equalsIgnoreCase(name.trim())) {
                throw new IllegalArgumentException("Category name already exists.");
            }
        }
    }
}
