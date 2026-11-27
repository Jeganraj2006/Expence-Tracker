package com.smartexpense.controller;

import com.smartexpense.dto.CategoryDtos.CategoryRequest;
import com.smartexpense.dto.CategoryDtos.CategoryResponse;
import com.smartexpense.entity.TransactionType;
import com.smartexpense.security.CurrentUser;
import com.smartexpense.service.CategoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CurrentUser currentUser;
    private final CategoryService categoryService;

    public CategoryController(CurrentUser currentUser, CategoryService categoryService) {
        this.currentUser = currentUser;
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list(@RequestParam(required = false) TransactionType type) {
        return categoryService.list(currentUser.get(), type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest req) {
        return categoryService.create(currentUser.get(), req);
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return categoryService.update(currentUser.get(), id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        categoryService.delete(currentUser.get(), id);
    }
}
