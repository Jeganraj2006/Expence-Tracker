package com.smartexpense.dto;

import com.smartexpense.entity.Transaction;
import com.smartexpense.entity.TransactionType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class TransactionDtos {
    private TransactionDtos() {}

    public record TransactionRequest(
            @NotNull @DecimalMin(value = "0.01", message = "must be at least 0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @NotNull TransactionType type,
            @Size(max = 255) String description,
            @NotNull LocalDate date,
            @NotNull Long categoryId) {}

    public record TransactionResponse(Long id, BigDecimal amount, TransactionType type, String description,
                                      LocalDate date, Long categoryId, String categoryName) {
        public static TransactionResponse from(Transaction t) {
            return new TransactionResponse(t.getId(), t.getAmount(), t.getType(), t.getDescription(),
                    t.getTransactionDate(), t.getCategory().getId(), t.getCategory().getName());
        }
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
