package com.smartexpense.service;

import com.smartexpense.dto.TransactionDtos.PageResponse;
import com.smartexpense.dto.TransactionDtos.TransactionRequest;
import com.smartexpense.dto.TransactionDtos.TransactionResponse;
import com.smartexpense.entity.Category;
import com.smartexpense.entity.Transaction;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.entity.User;
import com.smartexpense.exception.BadRequestException;
import com.smartexpense.exception.ResourceNotFoundException;
import com.smartexpense.repository.CategoryRepository;
import com.smartexpense.repository.TransactionRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TransactionService {

    private final TransactionRepository transactions;
    private final CategoryRepository categories;

    public TransactionService(TransactionRepository transactions, CategoryRepository categories) {
        this.transactions = transactions;
        this.categories = categories;
    }

    public PageResponse<TransactionResponse> list(User user, TransactionType type, Long categoryId,
                                                  LocalDate from, LocalDate to, String search, Pageable pageable) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("'from' date must not be after 'to' date");
        }
        Page<Transaction> page = transactions.findAll(filter(user.getId(), type, categoryId, from, to, search), pageable);
        List<TransactionResponse> content = page.getContent().stream().map(TransactionResponse::from).toList();
        return new PageResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    public TransactionResponse get(User user, Long id) {
        return TransactionResponse.from(find(user, id));
    }

    @Transactional
    public TransactionResponse create(User user, TransactionRequest req) {
        Transaction t = new Transaction();
        t.setUser(user);
        apply(t, user, req);
        return TransactionResponse.from(transactions.save(t));
    }

    @Transactional
    public TransactionResponse update(User user, Long id, TransactionRequest req) {
        Transaction t = find(user, id);
        apply(t, user, req);
        return TransactionResponse.from(transactions.save(t));
    }

    @Transactional
    public void delete(User user, Long id) {
        transactions.delete(find(user, id));
    }

    private Transaction find(User user, Long id) {
        return transactions.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
    }

    private void apply(Transaction t, User user, TransactionRequest req) {
        Category category = categories.findByIdAndUserId(req.categoryId(), user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (category.getType() != req.type()) {
            throw new BadRequestException("Category type does not match the transaction type");
        }
        t.setAmount(req.amount());
        t.setType(req.type());
        t.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        t.setTransactionDate(req.date());
        t.setCategory(category);
    }

    private static Specification<Transaction> filter(Long userId, TransactionType type, Long categoryId,
                                                     LocalDate from, LocalDate to, String search) {
        return (root, query, cb) -> {
            // Fetch the category in the same query (but not in the count query Spring Data runs for paging).
            if (query != null && !Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                root.fetch("category", JoinType.LEFT);
            }
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("user").get("id"), userId));
            if (type != null) p.add(cb.equal(root.get("type"), type));
            if (categoryId != null) p.add(cb.equal(root.get("category").get("id"), categoryId));
            if (from != null) p.add(cb.greaterThanOrEqualTo(root.get("transactionDate"), from));
            if (to != null) p.add(cb.lessThanOrEqualTo(root.get("transactionDate"), to));
            if (search != null && !search.isBlank()) {
                p.add(cb.like(cb.lower(root.get("description")), "%" + search.trim().toLowerCase() + "%"));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
