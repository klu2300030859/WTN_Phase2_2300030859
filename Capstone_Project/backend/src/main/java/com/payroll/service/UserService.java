package com.payroll.service;

import com.payroll.common.BadRequestException;
import com.payroll.common.ConflictException;
import com.payroll.common.PageResponse;
import com.payroll.common.ResourceNotFoundException;
import com.payroll.dto.auth.UserSummaryDto;
import com.payroll.dto.user.CreateUserRequest;
import com.payroll.dto.user.ResetPasswordRequest;
import com.payroll.dto.user.UpdateUserRequest;
import com.payroll.entity.Role;
import com.payroll.entity.User;
import com.payroll.repository.UserRepository;
import com.payroll.security.SecurityUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryDto> listUsers(String search, Role role, Boolean active, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String trimmedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.ASC, "username"));
        Page<UserSummaryDto> result = userRepository.searchUsers(trimmedSearch, role, active, pageable)
                .map(UserSummaryDto::from);
        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getUserById(Long id) {
        User user = findUser(id);
        return UserSummaryDto.from(user);
    }

    @Transactional
    public UserSummaryDto createUser(CreateUserRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username '" + username + "' is already taken.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email '" + email + "' is already registered.");
        }

        User user = new User(username, email, passwordEncoder.encode(request.getPassword()), request.getRole());
        return UserSummaryDto.from(userRepository.save(user));
    }

    @Transactional
    public UserSummaryDto updateUser(Long id, UpdateUserRequest request) {
        User user = findUser(id);
        String email = request.getEmail().trim().toLowerCase();

        if (!user.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email '" + email + "' is already registered.");
        }
        if (user.getId().equals(SecurityUtils.currentUserId()) && !request.getActive()) {
            throw new BadRequestException("You cannot deactivate your own account.");
        }
        if (user.getId().equals(SecurityUtils.currentUserId()) && request.getRole() != Role.ADMIN) {
            throw new BadRequestException("You cannot remove your own ADMIN role.");
        }

        user.setEmail(email);
        user.setRole(request.getRole());
        user.setActive(request.getActive());
        return UserSummaryDto.from(userRepository.save(user));
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = findUser(id);
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public UserSummaryDto toggleStatus(Long id, boolean active) {
        User user = findUser(id);
        if (user.getId().equals(SecurityUtils.currentUserId()) && !active) {
            throw new BadRequestException("You cannot deactivate your own account.");
        }
        user.setActive(active);
        return UserSummaryDto.from(userRepository.save(user));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
