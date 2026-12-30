package com.krev.finances.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovementConfirmationOutboxJpaRepository
        extends JpaRepository<MovementConfirmationOutboxEntity, Long> {
    List<MovementConfirmationOutboxEntity> findTop100ByPublishedAtIsNullOrderByIdAsc();
}
