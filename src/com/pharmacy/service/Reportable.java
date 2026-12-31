package com.pharmacy.service;

import java.util.List;

/** A report: the first row holds the column headings. */
public interface Reportable {
    List<String[]> generateReport();
}
