package com.example.shop.user.config;

import com.example.shop.user.model.Role;
import com.example.shop.user.model.User;
import com.example.shop.user.repository.RoleRepository;
import com.example.shop.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Создаёт роли и тестовых пользователей (admin / manager / user), если включено app.seed.enabled. */
@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roles;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    @Value("${app.seed.enabled:false}") private boolean enabled;
    @Value("${app.seed.admin-password:admin123}") private String adminPassword;
    @Value("${app.seed.manager-password:manager123}") private String managerPassword;
    @Value("${app.seed.user-password:user123}") private String userPassword;

    public DataInitializer(RoleRepository roles, UserRepository users, PasswordEncoder encoder) {
        this.roles = roles;
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        Role admin = role("admin");
        Role manager = role("manager");
        Role user = role("user");
        if (!enabled) return;
        createUser("admin", adminPassword, "+70000000001", admin);
        createUser("manager", managerPassword, "+70000000002", manager);
        createUser("user", userPassword, "+70000000003", user);
    }

    private Role role(String name) {
        return roles.findByRoleName(name).orElseGet(() -> {
            log.info("Created role {}", name);
            return roles.save(new Role(name));
        });
    }

    private void createUser(String username, String rawPassword, String phone, Role role) {
        if (users.existsByUsername(username)) return;
        User u = new User();
        u.setUsername(username);
        u.setPassword(encoder.encode(rawPassword));
        u.setPhone(phone);
        u.setRole(role);
        users.save(u);
        log.info("Created user {} with role {}", username, role.getRoleName());
    }
}
