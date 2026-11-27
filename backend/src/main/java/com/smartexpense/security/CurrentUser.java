package com.smartexpense.security;

import com.smartexpense.entity.User;
import com.smartexpense.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Resolves the logged-in user entity from the security context. */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new BadCredentialsException("Not authenticated");
        }
        return users.findByEmail(auth.getName())
                .orElseThrow(() -> new BadCredentialsException("User not found"));
    }
}
