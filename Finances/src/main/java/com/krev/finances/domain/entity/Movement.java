package com.krev.finances.domain.entity;

import com.krev.finances.domain.exceptions.DomainEntityException;
import com.krev.finances.domain.valueobject.MovementType;
import lombok.Getter;

import java.io.Serializable;
import java.time.LocalDate;

@Getter
public class Movement implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;

    private MovementType type;

    private Long amount;

    private LocalDate date;

    private String description;

    private Long userId;

    public Movement(Long id, MovementType type, Long amount, String description, Long userId) {
        if(amount != null && amount > 0L) {
            this.amount = amount;
        }
        else {
            throw new DomainEntityException("Invalid amount value entered");
        }

        this.id = id;
        this.type = type;
        this.date = LocalDate.now();
        this.description = description;
        this.userId = userId;
    }

    public Movement(MovementType type, Long amount, String description, Long userId) {
        if(amount != null && amount > 0L) {
            this.amount = amount;
        }
        else {
            throw new DomainEntityException("Invalid amount value entered");
        }

        this.type = type;
        this.date = LocalDate.now();
        this.description = description;
        this.userId = userId;
    }

    public Movement(Long id, MovementType type, Long amount, LocalDate date, String description, Long userId) {
        if(amount != null && amount > 0L) {
            this.amount = amount;
        }
        else {
            throw new DomainEntityException("Invalid amount value entered");
        }

        this.id = id;
        this.type = type;
        this.date = date;
        this.description = description;
        this.userId = userId;
    }

    public Movement(MovementType type, Long amount, LocalDate date, String description, Long userId) {
        if(amount != null && amount > 0L) {
            this.amount = amount;
        }
        else {
            throw new DomainEntityException("Invalid amount value entered");
        }

        this.type = type;
        this.date = date;
        this.description = description;
        this.userId = userId;
    }
}
