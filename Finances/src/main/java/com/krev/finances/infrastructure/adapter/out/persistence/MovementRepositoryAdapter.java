package com.krev.finances.infrastructure.adapter.out.persistence;

import com.krev.finances.domain.entity.Movement;
import com.krev.finances.application.port.out.MovementRepositoryPort;
import com.krev.finances.infrastructure.configuration.MovementCacheVersion;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Repository
public class MovementRepositoryAdapter implements MovementRepositoryPort {
    private final MovementJpaRepository repository;
    private final MovementCacheVersion cacheVersion;

    public MovementRepositoryAdapter(
            MovementJpaRepository repository,
            MovementCacheVersion cacheVersion
    ) {
        this.repository = repository;
        this.cacheVersion = cacheVersion;
    }

    private MovementEntity toEntity(Movement domain) {
        MovementEntity entity = new MovementEntity();

        entity.setAmount(domain.getAmount());

        entity.setType(domain.getType());

        entity.setDate(domain.getDate());

        entity.setDescription(domain.getDescription());

        entity.setUserId(domain.getUserId());

        return entity;
    }

    private Movement toDomain(MovementEntity entity) {
        return new Movement(
                entity.getId(),
                entity.getType(),
                entity.getAmount(),
                entity.getDate(),
                entity.getDescription(),
                entity.getUserId()
        );
    }

    private Movement toDatedDomain(MovementEntity entity) {
        return new Movement(
                entity.getId(),
                entity.getType(),
                entity.getAmount(),
                entity.getDate(),
                entity.getDescription(),
                entity.getUserId()
        );
    }

    private List<Movement> toListedDomain(List<MovementEntity> listedEntity) {
        List<Movement> movementList = new ArrayList<>();

        for (MovementEntity movementEntity : listedEntity) {
            movementList.add(toDatedDomain(movementEntity));
        }

        return movementList;
    }

    @Override
    public Movement save(Movement movement) {
        Movement savedMovement = toDomain(repository.save(toEntity(movement)));
        cacheVersion.invalidate(savedMovement.getUserId());
        return savedMovement;
    }

    @Override
    @Cacheable(cacheNames = "movementByPeriod", keyGenerator = "movementCacheKeyGenerator")
    public List<Movement> findByDateBetween(LocalDate initialDate, LocalDate finalDate, Long userId) {
        return toListedDomain(repository.findByDateBetweenAndUserId(initialDate, finalDate, userId));
    }
}
