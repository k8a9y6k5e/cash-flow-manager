package com.krev.finances.application.usecase;

import com.krev.finances.application.exceptions.InvalidMovementPeriodException;
import com.krev.finances.application.exceptions.NoMovementsFoundException;
import com.krev.finances.application.dto.GetMovementPerMonthDto;
import com.krev.finances.application.port.out.MovementRepositoryPort;
import com.krev.finances.domain.entity.Movement;
import com.krev.finances.domain.valueobject.MovementType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMovementPerMonthServiceTest {
    @Mock
    private MovementRepositoryPort repository;

    @InjectMocks
    private GetMovementPerMonthService service;

    @Test
    void searchesFullMonthAndScopesResultsToUser() {
        GetMovementPerMonthDto request = new GetMovementPerMonthDto(2, 2024, 1L);

        List<Movement> movements = List.of(
                new Movement(
                        MovementType.EXPENSE,
                        100L,
                        LocalDate.of(2024, 2, 29), "rent",
                        1L
                )
        );

        when(repository.findByDateBetween(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29), 1L))
                .thenReturn(movements);

        assertEquals(movements, service.execute(request));

        verify(repository).findByDateBetween(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29), 1L);
    }

    @Test
    void usesCurrentYearWhenYearIsNotProvided() {
        int currentYear = LocalDate.now().getYear();

        GetMovementPerMonthDto request = new GetMovementPerMonthDto(1, null, 1L);

        when(
            repository.findByDateBetween(
                    LocalDate.of(currentYear, 1, 1),
                    LocalDate.of(currentYear, 1, 31),
                    1L)
            ).thenReturn(
                List.of(
                        new Movement(
                                MovementType.INCOME,
                                1L,
                                LocalDate.of(
                                        currentYear,
                                        1,
                                        1
                                ), null, 1L)));

        service.execute(request);

        verify(repository).findByDateBetween(
            LocalDate.of(
                currentYear,
                1,
                1),
                LocalDate.of(currentYear, 1, 31), 1L);
    }

    @Test
    void throwsWhenNoMovementsAreFound() {
        when(repository.findByDateBetween(
                LocalDate.of(
                        2026,
                        1,
                        1
                ), LocalDate.of(
                        2026,
                        1,
                        31
                ), 1L)
        )
                .thenReturn(List.of());

        NoMovementsFoundException exception = assertThrows(
                NoMovementsFoundException.class,
                () -> service.execute(new GetMovementPerMonthDto(1, 2026, 1L))
        );

        assertEquals("No movements found for the requested period", exception.getMessage());
    }

    @Test
    void rejectsInvalidMovementPeriodsBeforeQueryingRepository() {
        assertThrows(InvalidMovementPeriodException.class,
                () -> service.execute(new GetMovementPerMonthDto(null, 2026, 1L)));
        assertThrows(InvalidMovementPeriodException.class,
                () -> service.execute(new GetMovementPerMonthDto(0, 2026, 1L)));
        assertThrows(InvalidMovementPeriodException.class,
                () -> service.execute(new GetMovementPerMonthDto(13, 2026, 1L)));
        assertThrows(InvalidMovementPeriodException.class,
                () -> service.execute(new GetMovementPerMonthDto(1, 1_000_000_000, 1L)));

        org.mockito.Mockito.verifyNoInteractions(repository);
    }
}
