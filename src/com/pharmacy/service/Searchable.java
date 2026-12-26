package com.pharmacy.service;

import java.util.List;

public interface Searchable<T> {

    List<T> search(String keyword);
}
