package com.pharmacy.util;

import com.pharmacy.exception.PharmacyException;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Saves report rows as a CSV or TXT file. */
public final class ReportExporter {
    private ReportExporter() {
    }

    public static void toCsv(List<String[]> rows, Path file) {
        write(rows, file, true);
    }

    public static void toTxt(List<String[]> rows, Path file) {
        write(rows, file, false);
    }

    private static void write(List<String[]> rows, Path file, boolean csv) {
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            for (String[] row : rows) {
                String[] cells = new String[row.length];
                for (int i = 0; i < row.length; i++) {
                    String value = row[i] == null ? "" : row[i];
                    cells[i] = csv ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
                }
                out.println(String.join(csv ? "," : "\t", cells));
            }
            if (out.checkError()) {
                throw new PharmacyException("Could not save the report.");
            }
        } catch (IOException e) {
            throw new PharmacyException("Could not save the report.", e);
        }
    }
}
