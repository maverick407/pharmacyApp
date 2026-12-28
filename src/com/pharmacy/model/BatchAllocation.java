package com.pharmacy.model;

/** How many units FEFO took from one batch. */
public record BatchAllocation(int batchId, int quantity) {
}