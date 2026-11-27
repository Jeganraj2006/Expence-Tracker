package com.smartexpense.repository;

import com.smartexpense.dto.CategoryTotal;
import com.smartexpense.entity.Transaction;
import com.smartexpense.entity.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    boolean existsByCategoryId(Long categoryId);

    /** Total income or expense in a date range (null when there are no rows). */
    @Query("select sum(t.amount) from Transaction t "
            + "where t.user.id = :userId and t.type = :type "
            + "and t.transactionDate between :from and :to")
    BigDecimal sumByType(@Param("userId") Long userId,
                         @Param("type") TransactionType type,
                         @Param("from") LocalDate from,
                         @Param("to") LocalDate to);

    /** Category-wise totals, biggest first. */
    @Query("select new com.smartexpense.dto.CategoryTotal(c.id, c.name, c.discretionary, c.elasticity, sum(t.amount)) "
            + "from Transaction t join t.category c "
            + "where t.user.id = :userId and t.type = :type "
            + "and t.transactionDate between :from and :to "
            + "group by c.id, c.name, c.discretionary, c.elasticity "
            + "order by sum(t.amount) desc")
    List<CategoryTotal> categoryTotals(@Param("userId") Long userId,
                                       @Param("type") TransactionType type,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);

    /** Rows of [month (1-12), type, total] for a date range - used for the yearly trend. */
    @Query("select month(t.transactionDate), t.type, sum(t.amount) from Transaction t "
            + "where t.user.id = :userId and t.transactionDate between :from and :to "
            + "group by month(t.transactionDate), t.type")
    List<Object[]> monthlyTotals(@Param("userId") Long userId,
                                 @Param("from") LocalDate from,
                                 @Param("to") LocalDate to);
}
