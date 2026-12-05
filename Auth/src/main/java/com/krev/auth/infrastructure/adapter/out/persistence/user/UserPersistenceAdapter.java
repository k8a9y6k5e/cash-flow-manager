package com.krev.auth.infrastructure.adapter.out.persistence.user;

import com.krev.auth.application.port.out.UserRepositoryAdapter;
import com.krev.auth.application.exceptions.UserNotFoundException;
import com.krev.auth.domain.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserPersistenceAdapter implements UserRepositoryAdapter {
    private final UserJpaRepository userJpaRepository;

    public UserPersistenceAdapter(UserJpaRepository userJpaRepository) {
        this.userJpaRepository = userJpaRepository;
    }

    @Override
    public User save(User user) {
        UserJpaEntity entity = this.toEntity(user);

        return this.toDomain(userJpaRepository.save(entity));
    }

    @Override
    public User findById(Long id) {
        return this.toDomain(userJpaRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found")));
    }

    @Override
    public User findByEmail(String email) {
        return this.toDomain(
                userJpaRepository.findByEmail(email).orElse(null)
        );
    }

    @Override
    public User findByUsername(String username) {
        return this.toDomain(
                userJpaRepository.findByUsername(username)
                        .orElseThrow(() -> new UserNotFoundException("User not found"))
        );
    }

    private UserJpaEntity toEntity(User user){
        UserJpaEntity entity = user.getId() == null
                ? new UserJpaEntity()
                : userJpaRepository.findById(user.getId())
                        .orElseThrow(() -> new UserNotFoundException("User not found"));

        entity.setUsername(user.getUsername());
        entity.setPassword(user.getPassword());
        entity.setEmail(user.getEmail());
        entity.setBalance(user.getBalance());

        return entity;
    }

    private User toDomain(UserJpaEntity entity){
        return entity != null ? new User(
                entity.getId(),
                entity.getUsername(),
                entity.getPassword(),
                entity.getEmail(),
                entity.getBalance()
        ) : null;
    }
}
