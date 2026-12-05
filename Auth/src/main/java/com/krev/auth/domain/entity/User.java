package com.krev.auth.domain.entity;

import com.krev.auth.domain.exceptions.DomainEntityException;
import lombok.Getter;

@Getter
public class User {
    private Long id;
    private String username;
    private String password;
    private String email;
    private Long balance;

    public User(Long id, String username, String password, String email) {
        this.validate(username, password, email);

        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.balance = 0L;
    }

    public User(String username, String password, String email) {
        this.validate(username, password, email);

        this.username = username;
        this.password = password;
        this.email = email;
        this.balance = 0L;
    }

    public User(Long id, String username, String password, String email, Long balance) {
        this.validate(username, password, email);

        this.id = id;
        this.username = username;
        this.password = password;
        this.email = email;
        this.balance = balance == null ? 0L : balance;
    }

    public void updateBalance(String movementType, Long amount) {
        if (amount == null || amount <= 0L) {
            throw new DomainEntityException("Movement amount must be positive");
        }

        long currentBalance = balance == null ? 0L : balance;

        if ("INCOME".equalsIgnoreCase(movementType)) {
            try {
                this.balance = Math.addExact(currentBalance, amount);
            } catch (ArithmeticException exception) {
                throw new DomainEntityException("Balance exceeds supported range", exception);
            }
        } else if ("EXPENSE".equalsIgnoreCase(movementType)) {
            try {
                this.balance = Math.subtractExact(currentBalance, amount);
            } catch (ArithmeticException exception) {
                throw new DomainEntityException("Balance exceeds supported range", exception);
            }
        } else {
            throw new DomainEntityException("Unsupported movement type: " + movementType);
        }
    }

    private void validate(String username, String password, String email) {
        if(username == null || username.isBlank()) {
            throw new DomainEntityException("Username can't be null or empty");
        }

        if(password == null || password.isBlank()) {
            throw new DomainEntityException("Password can't be null or empty");
        }

        if(email == null || email.isBlank()) {
            throw new DomainEntityException("Email can't be null or empty");
        }
    }
}
