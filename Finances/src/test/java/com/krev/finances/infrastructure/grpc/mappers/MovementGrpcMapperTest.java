package com.krev.finances.infrastructure.grpc.mappers;

import com.krev.finances.application.dto.CreateMovementDto;
import com.krev.finances.application.dto.GetMovementPerMonthDto;
import com.krev.finances.domain.entity.Movement;
import com.krev.finances.domain.valueobject.MovementType;
import com.krev.finances.infrastructure.exceptions.InvalidMovementTypeException;
import com.krev.finances.infrastructure.grpc.CreateMovementRequest;
import com.krev.finances.infrastructure.grpc.CreateMovementResponse;
import com.krev.finances.infrastructure.grpc.GetMovementsByMonthRequest;
import com.krev.finances.infrastructure.grpc.GetMovementsByMonthResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MovementGrpcMapperTest {
    private final MovementGrpcMapper mapper = new MovementGrpcMapper();

    @Test
    void mapsCreateRequestWithAuthenticatedUser() {
        CreateMovementRequest request = CreateMovementRequest.newBuilder()
                .setType(com.krev.finances.infrastructure.grpc.MovementType.EXPENSE)
                .setAmount(55L).setDescription("food").build();

        assertEquals(
                new CreateMovementDto(
                        MovementType.EXPENSE,
                        55L,
                        "food",
                        1L
                ), mapper.toDomain(request, "1"));
    }

    @Test
    void rejectsUnspecifiedMovementType() {
        CreateMovementRequest request = CreateMovementRequest.newBuilder().setAmount(10L).build();

        assertThrows(
                InvalidMovementTypeException.class, () -> mapper.toDomain(request, "1")
        );
    }

    @Test
    void mapsMovementToGrpcResponse() {
        Movement movement = new Movement(
                1L,
                MovementType.INCOME,
                100L,
                LocalDate.of(2026, 4, 2),
                "salary",
                1L
        );

        CreateMovementResponse response = mapper.toGrpc(movement);

        assertEquals(1L, response.getId());
        assertEquals(com.krev.finances.infrastructure.grpc.MovementType.INCOME, response.getType());
        assertEquals(100L, response.getAmount());
        assertEquals("2026-04-02", response.getDate());
        assertEquals("salary", response.getDescription());
        assertEquals(1L, response.getUserId());
    }

    @Test
    void mapsPeriodAndListedMovements() {
        GetMovementsByMonthRequest request = GetMovementsByMonthRequest.newBuilder().setMonth(4).setYear(2026).build();
        assertEquals(
                new GetMovementPerMonthDto(4, 2026, 1L),
                mapper.toPeriod(request, "1")
        );

        Movement movement = new Movement(
                1L,
                MovementType.EXPENSE,
                25L,
                LocalDate.of(2026, 4, 2),
                null,
                1L
        );

        GetMovementsByMonthResponse response = mapper.toGrpc(List.of(movement));

        assertEquals(1, response.getMovementsCount());
        assertEquals(1L, response.getMovements(0).getId());
        assertEquals(com.krev.finances.infrastructure.grpc.MovementType.EXPENSE, response.getMovements(0).getType());
        assertEquals("2026-04-02", response.getMovements(0).getDate());
        assertEquals("", response.getMovements(0).getDescription());
        assertEquals(1L, response.getMovements(0).getUserId());
    }
}
