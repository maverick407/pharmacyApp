package com.pharmacy.service;

import com.pharmacy.dao.CategoryDAO;
import com.pharmacy.model.Category;
import java.util.List;

public class CategoryService {

    private final CategoryDAO dao = new CategoryDAO();

    public void add(Category category) {
        checkDuplicate(category);
        dao.insert(category);
    }

    public void update(int id, String name, String description) {
        Category category = new Category(id, name, description);
        checkDuplicate(category);
        dao.update(category);
    }

    public void setActive(int id, boolean active) {
        dao.setActive(id, active);
    }

    public List<Category> findActive() {
        return dao.findActive();
    }

    private void checkDuplicate(Category category) {
        for (Category c : dao.findActive()) {
            if (c.getCategoryId() != category.getCategoryId()
                    && c.getCategoryName().equalsIgnoreCase(category.getCategoryName())) {
                throw new com.pharmacy.exception.InvalidInputException("Category name already exists.");
            }
        }
    }
}
