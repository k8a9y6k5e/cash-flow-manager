package com.krev.finances.infrastructure.grpc;

import com.krev.finances.application.exceptions.InvalidMovementPeriodException;
import com.krev.finances.application.exceptions.NoMovementsFoundException;
import com.krev.finances.application.exceptions.ApplicationException;
import com.krev.finances.domain.exceptions.DomainEntityException;
import com.krev.finances.domain.exceptions.DomainException;
import com.krev.finances.infrastructure.exceptions.InfrastructureException;
import com.krev.finances.infrastructure.exceptions.InvalidMovementTypeException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsInvalidMovementPeriodToInvalidArgument() {
        InvalidMovementPeriodException exception =
                new InvalidMovementPeriodException("Month must be between 1 and 12");

        assertStatus(Status.INVALID_ARGUMENT, handler.invalidMovementPeriodExceptionHandle(exception), exception);
    }

    @Test
    void mapsNoMovementsFoundToNotFound() {
        NoMovementsFoundException exception =
                new NoMovementsFoundException("No movements found for the requested period");

        assertStatus(Status.NOT_FOUND, handler.noMovementsFoundExceptionHandle(exception), exception);
    }

    @Test
    void mapsApplicationExceptionToInternal() {
        ApplicationException exception = new ApplicationException("Application error") { };

        assertStatus(Status.INTERNAL, handler.applicationExceptionHandle(exception), exception);
    }

    @Test
    void mapsDomainExceptionToInternal() {
        DomainException exception = new DomainException("Domain error") { };

        assertStatus(Status.INTERNAL, handler.domainExceptionHandle(exception), exception);
    }

    @Test
    void mapsInfrastructureExceptionToInternal() {
        InfrastructureException exception = new InfrastructureException("Infrastructure error") { };

        assertStatus(Status.INTERNAL, handler.infrastructureExceptionHandle(exception), exception);
    }

    @Test
    void mapsDomainEntityExceptionToInvalidArgument() {
        DomainEntityException exception = new DomainEntityException("Invalid domain entity");

        assertStatus(Status.INVALID_ARGUMENT, handler.domainEntityExceptionHandle(exception), exception);
    }

    @Test
    void mapsInvalidMovementTypeToInvalidArgument() {
        InvalidMovementTypeException exception = new InvalidMovementTypeException("Invalid movement type");

        assertStatus(Status.INVALID_ARGUMENT, handler.invalidMovementTypeExceptionHandle(exception), exception);
    }

    @Test
    void mapsUnexpectedExceptionToInternal() {
        Exception exception = new Exception("Unexpected error");

        assertStatus(Status.INTERNAL, handler.unexpectedExceptionHandle(exception), exception);
    }

    private void assertStatus(Status expectedStatus, StatusRuntimeException response, Exception exception) {
        assertEquals(expectedStatus.getCode(), response.getStatus().getCode());
        assertEquals(exception.getMessage(), response.getStatus().getDescription());
    }
}
