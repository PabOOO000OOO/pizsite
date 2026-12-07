package com.example.shop.user.service;

import com.example.shop.common.ApiException;
import com.example.shop.user.dto.Dtos.*;
import com.example.shop.user.model.Role;
import com.example.shop.user.model.User;
import com.example.shop.user.repository.RoleRepository;
import com.example.shop.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserService {
    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.roles = roles;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    // ---------- аутентификация ----------
    public UserResponse register(RegisterRequest r) {
        if (users.existsByUsername(r.username())) throw ApiException.conflict("Username already exists");
        Role role = roles.findByRoleName("user")
                .orElseThrow(() -> ApiException.unavailable("Default role 'user' is not configured"));
        User u = build(new User(), r.username(), r.password(), r.phone(), role);
        log.info("Registered user {}", u.getUsername());
        return toResponse(users.save(u));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest r) {
        User u = users.findByUsername(r.username())
                .filter(x -> encoder.matches(r.password(), x.getPassword()))
                .orElseThrow(() -> {
                    log.warn("Failed login for {}", r.username());
                    return ApiException.unauthorized("Wrong username or password");
                });
        log.info("User {} logged in", u.getUsername());
        return new TokenResponse(jwt.generate(u), "Bearer", u.getUsername(), u.getRole().getRoleName());
    }

    // ---------- CRUD ----------
    @Transactional(readOnly = true)
    public List<UserResponse> findAll(int page, int size) {
        return users.findAll(PageRequest.of(page, size)).map(this::toResponse).getContent();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(int id) {
        return toResponse(get(id));
    }

    public UserResponse create(UserRequest r) {
        if (r.password() == null || r.password().length() < 4)
            throw ApiException.badRequest("password must be at least 4 characters");
        if (users.existsByUsername(r.username())) throw ApiException.conflict("Username already exists");
        return toResponse(users.save(build(new User(), r.username(), r.password(), r.phone(), getRole(r.roleId()))));
    }

    public UserResponse update(int id, UserRequest r) {
        User u = get(id);
        if (!u.getUsername().equals(r.username()) && users.existsByUsername(r.username()))
            throw ApiException.conflict("Username already exists");
        u.setUsername(r.username());
        u.setPhone(r.phone());
        u.setRole(getRole(r.roleId()));
        if (r.password() != null && !r.password().isBlank()) u.setPassword(encoder.encode(r.password()));
        return toResponse(users.save(u));
    }

    public void delete(int id) {
        users.delete(get(id));
        log.info("Deleted user {}", id);
    }

    // ---------- роли ----------
    @Transactional(readOnly = true)
    public List<Role> findRoles() { return roles.findAll(); }

    public Role createRole(String name) {
        if (roles.findByRoleName(name).isPresent()) throw ApiException.conflict("Role already exists");
        return roles.save(new Role(name));
    }

    public void deleteRole(int id) {
        Role r = getRole(id);
        if (users.existsByRoleRoleId(id)) throw ApiException.conflict("Role is used by users");
        roles.delete(r);
    }

    // ---------- helpers ----------
    private User get(int id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User not found: " + id));
    }

    private Role getRole(int id) {
        return roles.findById(id).orElseThrow(() -> ApiException.notFound("Role not found: " + id));
    }

    private User build(User u, String username, String password, String phone, Role role) {
        u.setUsername(username);
        u.setPassword(encoder.encode(password));
        u.setPhone(phone);
        u.setRole(role);
        return u;
    }

    private UserResponse toResponse(User u) {
        return new UserResponse(u.getUserId(), u.getUsername(), u.getPhone(), u.getRole().getRoleName());
    }
}
