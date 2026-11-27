package com.smartexpense.controller;

import com.smartexpense.dto.AuthDtos.SavingsGoalRequest;
import com.smartexpense.dto.AuthDtos.UserResponse;
import com.smartexpense.security.CurrentUser;
import com.smartexpense.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final CurrentUser currentUser;
    private final UserService userService;

    public UserController(CurrentUser currentUser, UserService userService) {
        this.currentUser = currentUser;
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me() {
        return UserResponse.from(currentUser.get());
    }

    @PutMapping("/savings-goal")
    public UserResponse updateSavingsGoal(@Valid @RequestBody SavingsGoalRequest req) {
        return userService.updateSavingsGoal(currentUser.get(), req.monthlySavingsGoal());
    }
}
