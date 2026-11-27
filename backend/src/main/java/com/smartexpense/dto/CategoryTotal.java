package com.smartexpense.dto;

import java.math.BigDecimal;

/** Projection used by the category-wise report query. */
public record CategoryTotal(Long categoryId, String name, boolean discretionary, double elasticity, BigDecimal total) {
}
