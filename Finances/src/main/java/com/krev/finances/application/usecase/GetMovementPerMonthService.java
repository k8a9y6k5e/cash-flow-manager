package com.krev.finances.application.usecase;

import com.krev.finances.application.exceptions.InvalidMovementPeriodException;
import com.krev.finances.application.exceptions.NoMovementsFoundException;
import com.krev.finances.application.dto.GetMovementPerMonthDto;
import com.krev.finances.application.port.in.GetMovementPerMonthUseCase;
import com.krev.finances.domain.entity.Movement;
import com.krev.finances.application.port.out.MovementRepositoryPort;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class GetMovementPerMonthService implements GetMovementPerMonthUseCase {
    private final MovementRepositoryPort repositoryPort;

    public GetMovementPerMonthService(MovementRepositoryPort repositoryPort){
        this.repositoryPort = repositoryPort;
    }

    @Override
    public List<Movement> execute(GetMovementPerMonthDto body) {
        if (body == null || body.month() == null || body.month() < 1 || body.month() > 12) {
            throw new InvalidMovementPeriodException("Month must be between 1 and 12");
        }

        Integer year =
                body.year() != null && body.year() != 0 ? body.year() : LocalDate.now().getYear();

        LocalDate initialDate;
        LocalDate finalDate;

        try {
            YearMonth month = YearMonth.of(year, body.month());
            initialDate = month.atDay(1);
            finalDate = month.atEndOfMonth();
        } catch (DateTimeException exception) {
            throw new InvalidMovementPeriodException("Year is outside the supported range", exception);
        }

        List<Movement> movements = repositoryPort.findByDateBetween(initialDate, finalDate, body.userId());

        if (movements.isEmpty()) {
            throw new NoMovementsFoundException("No movements found for the requested period");
        }

        return movements;
    }
}
