package com.pharmacy.util;

import com.pharmacy.exception.PharmacyException;
import com.pharmacy.model.Sale;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Writes a sale receipt to the receipts folder. */
public final class ReceiptWriter {
    private ReceiptWriter() {
    }

    /** itemLines holds one ready-made text line for each medicine sold. */
    public static Path write(Sale sale, String cashierName, List<String> itemLines) {
        List<String> lines = new ArrayList<>();
        lines.add("PHARMACY RECEIPT");
        lines.add("Sale ID : " + sale.getSaleId());
        lines.add("Date    : " + sale.getSaleDatetime());
        lines.add("Cashier : " + cashierName);
        lines.add("------------------------------");
        lines.addAll(itemLines);
        lines.add("------------------------------");
        lines.add(String.format("Subtotal : Rs. %.2f", sale.getSubtotal()));
        lines.add(String.format("Discount : Rs. %.2f", sale.getDiscount()));
        lines.add(String.format("Total    : Rs. %.2f", sale.getTotal()));
        lines.add("Paid by  : " + sale.getPaymentMethod());
        try {
            Path folder = Files.createDirectories(Path.of("receipts"));
            return Files.write(folder.resolve("receipt_" + sale.getSaleId() + ".txt"), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PharmacyException("Could not write the receipt.", e);
        }
    }
}
