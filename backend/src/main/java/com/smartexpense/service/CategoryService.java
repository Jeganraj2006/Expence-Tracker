package com.smartexpense.service;

import com.smartexpense.dto.CategoryDtos.CategoryRequest;
import com.smartexpense.dto.CategoryDtos.CategoryResponse;
import com.smartexpense.entity.Category;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.entity.User;
import com.smartexpense.exception.ConflictException;
import com.smartexpense.exception.ResourceNotFoundException;
import com.smartexpense.repository.CategoryRepository;
import com.smartexpense.repository.TransactionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {

    private record Seed(String name, TransactionType type, boolean discretionary, double elasticity) {}

    /*
     * Default categories, carried over from the original Smart Spending Analysis project:
     * the same expense heads, the same mandatory/discretionary split and the same elasticity weights.
     */
    private static final List<Seed> DEFAULTS = List.of(
            new Seed("Rent", TransactionType.EXPENSE, false, 0.0),
            new Seed("Loan Repayment", TransactionType.EXPENSE, false, 0.0),
            new Seed("Insurance", TransactionType.EXPENSE, false, 0.0),
            new Seed("Groceries", TransactionType.EXPENSE, false, 0.4),
            new Seed("Utilities", TransactionType.EXPENSE, false, 0.0),
            new Seed("Healthcare", TransactionType.EXPENSE, false, 0.0),
            new Seed("Education", TransactionType.EXPENSE, false, 0.0),
            new Seed("Transport", TransactionType.EXPENSE, true, 0.6),
            new Seed("Eating Out", TransactionType.EXPENSE, true, 0.9),
            new Seed("Entertainment", TransactionType.EXPENSE, true, 0.85),
            new Seed("Miscellaneous", TransactionType.EXPENSE, true, 0.7),
            new Seed("Salary", TransactionType.INCOME, false, 0.0),
            new Seed("Freelance", TransactionType.INCOME, false, 0.0),
            new Seed("Other Income", TransactionType.INCOME, false, 0.0));

    private final CategoryRepository categories;
    private final TransactionRepository transactions;

    public CategoryService(CategoryRepository categories, TransactionRepository transactions) {
        this.categories = categories;
        this.transactions = transactions;
    }

    @Transactional
    public void createDefaults(User user) {
        List<Category> list = DEFAULTS.stream().map(s -> {
            Category c = new Category();
            c.setUser(user);
            c.setName(s.name());
            c.setType(s.type());
            c.setDiscretionary(s.discretionary());
            c.setElasticity(s.elasticity());
            return c;
        }).toList();
        categories.saveAll(list);
    }

    public List<CategoryResponse> list(User user, TransactionType type) {
        List<Category> result = type == null
                ? categories.findByUserIdOrderByNameAsc(user.getId())
                : categories.findByUserIdAndTypeOrderByNameAsc(user.getId(), type);
        return result.stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(User user, CategoryRequest req) {
        String name = req.name().trim();
        if (categories.existsByUserIdAndNameIgnoreCaseAndType(user.getId(), name, req.type())) {
            throw new ConflictException("A category with this name already exists");
        }
        Category c = new Category();
        c.setUser(user);
        apply(c, req, name);
        return CategoryResponse.from(categories.save(c));
    }

    @Transactional
    public CategoryResponse update(User user, Long id, CategoryRequest req) {
        Category c = find(user, id);
        String name = req.name().trim();
        boolean identityChanged = !c.getName().equalsIgnoreCase(name) || c.getType() != req.type();
        if (identityChanged && categories.existsByUserIdAndNameIgnoreCaseAndType(user.getId(), name, req.type())) {
            throw new ConflictException("A category with this name already exists");
        }
        if (c.getType() != req.type() && transactions.existsByCategoryId(id)) {
            throw new ConflictException("Cannot change the type of a category that already has transactions");
        }
        apply(c, req, name);
        return CategoryResponse.from(categories.save(c));
    }

    @Transactional
    public void delete(User user, Long id) {
        Category c = find(user, id);
        if (transactions.existsByCategoryId(id)) {
            throw new ConflictException("Category has transactions. Move or delete them first.");
        }
        categories.delete(c);
    }

    private Category find(User user, Long id) {
        return categories.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private void apply(Category c, CategoryRequest req, String name) {
        c.setName(name);
        c.setType(req.type());
        boolean expense = req.type() == TransactionType.EXPENSE;
        c.setDiscretionary(expense && req.discretionary());
        c.setElasticity(expense ? req.elasticity() : 0.0);
    }
}
