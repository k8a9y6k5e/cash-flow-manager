package com.krev.auth.application.port.out;

import com.krev.auth.domain.entity.User;

public interface UserRepositoryAdapter {
    User save(User user);
    User findById(Long id);
    User findByEmail(String email);
    User findByUsername(String username);
    User findByGoogleSubject(String googleSubject);
}
