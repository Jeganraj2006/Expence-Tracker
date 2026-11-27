package com.smartexpense.service;

import com.smartexpense.dto.AuthDtos.UserResponse;
import com.smartexpense.entity.User;
import com.smartexpense.repository.UserRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional
    public UserResponse updateSavingsGoal(User user, BigDecimal goal) {
        user.setMonthlySavingsGoal(goal);
        return UserResponse.from(users.save(user));
    }
}
