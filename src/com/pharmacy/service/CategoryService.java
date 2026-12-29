package com.pharmacy.service;

import com.pharmacy.dao.CategoryDAO;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.model.Category;
import com.pharmacy.model.Permission;
import java.util.List;

public class CategoryService {

    private final CategoryDAO dao = new CategoryDAO();
    private final AuthService auth;

    public CategoryService(AuthService auth) {
        this.auth = auth;
    }

    public void add(Category category) {
        auth.require(Permission.MANAGE_CATALOGUE);
        checkDuplicate(category);
        dao.insert(category);
    }

    public void update(int id, String name, String description) {
        auth.require(Permission.MANAGE_CATALOGUE);
        Category category = new Category(id, name, description);
        checkDuplicate(category);
        dao.update(category);
    }

    public void setActive(int id, boolean active) {
        auth.require(Permission.MANAGE_CATALOGUE);
        dao.setActive(id, active);
    }

    public List<Category> findActive() {
        auth.requireLogin();
        return dao.findActive();
    }

    private void checkDuplicate(Category category) {
        for (Category c : dao.findActive()) {
            if (c.getCategoryId() != category.getCategoryId()
                    && c.getCategoryName().equalsIgnoreCase(category.getCategoryName())) {
                throw new InvalidInputException("Category name already exists.");
            }
        }
    }
}
