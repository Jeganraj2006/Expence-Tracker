package com.smartexpense.dto;

import com.smartexpense.entity.Category;
import com.smartexpense.entity.TransactionType;
import jakarta.validation.constraints.*;

public final class CategoryDtos {
    private CategoryDtos() {}

    public record CategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull TransactionType type,
            boolean discretionary,
            @DecimalMin("0.0") @DecimalMax("1.0") double elasticity) {}

    public record CategoryResponse(Long id, String name, TransactionType type, boolean discretionary, double elasticity) {
        public static CategoryResponse from(Category c) {
            return new CategoryResponse(c.getId(), c.getName(), c.getType(), c.isDiscretionary(), c.getElasticity());
        }
    }
}
