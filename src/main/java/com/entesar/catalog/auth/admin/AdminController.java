package com.entesar.catalog.auth.admin;

import com.entesar.catalog.auth.Role;
import com.entesar.catalog.auth.User;
import com.entesar.catalog.auth.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserRepository users;

    public AdminController(UserRepository users) {
        this.users = users;
    }

    @PutMapping("/{id}")
    public User update(@PathVariable Long id,
                       @RequestParam(required = false) String email,
                       @RequestParam(required = false) Role role) {
        User u = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (email != null && !email.isBlank()) u.setEmail(email.trim().toLowerCase());
        if (role != null) u.setRole(role);
        return users.save(u);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!users.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        users.deleteById(id);
    }
}
