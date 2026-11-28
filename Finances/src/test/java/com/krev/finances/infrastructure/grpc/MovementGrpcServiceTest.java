package com.krev.finances.infrastructure.grpc;

import com.krev.finances.application.dto.CreateMovementDto;
import com.krev.finances.application.dto.GetMovementPerMonthDto;
import com.krev.finances.application.port.in.CreateMovementUseCase;
import com.krev.finances.application.port.in.GetMovementPerMonthUseCase;
import com.krev.finances.domain.entity.Movement;
import com.krev.finances.infrastructure.grpc.mappers.MovementGrpcMapper;
import com.krev.finances.infrastructure.grpc.security.GrpcUserContext;
import io.grpc.Context;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovementGrpcServiceTest {
    @Mock
    private CreateMovementUseCase createMovementUseCase;
    @Mock
    private GetMovementPerMonthUseCase getMovementPerMonthUseCase;
    @Mock
    private MovementGrpcMapper mapper;
    @Mock
    private StreamObserver<CreateMovementResponse> createObserver;
    @Mock
    private StreamObserver<GetMovementsByMonthResponse> getObserver;
    @InjectMocks
    private MovementGrpcService service;

    @Test
    void createsMovementUsingAuthenticatedUserAndCompletesResponse() {
        CreateMovementRequest request = CreateMovementRequest.newBuilder()
                .setType(MovementType.INCOME)
                .setAmount(250L)
                .setDescription("salary")
                .build();

        CreateMovementDto dto = new CreateMovementDto(
                com.krev.finances.domain.valueobject.MovementType.INCOME,
                250L,
                "salary",
                42L
        );

        Movement movement = new Movement(
                1L,
                com.krev.finances.domain.valueobject.MovementType.INCOME,
                250L,
                LocalDate.of(2026, 1, 1),
                "salary", 42L);

        CreateMovementResponse response = CreateMovementResponse
                .newBuilder()
                .setId(1L)
                .setAmount(250L)
                .build();

        when(mapper.toDomain(request, "1")).thenReturn(dto);
        when(createMovementUseCase.execute(dto)).thenReturn(movement);
        when(mapper.toGrpc(movement)).thenReturn(response);

        Context context = Context.current().withValue(GrpcUserContext.USER_ID, "1");
        context.run(() -> service.create(request, createObserver));

        verify(createMovementUseCase).execute(dto);
        verify(createObserver).onNext(response);
        verify(createObserver).onCompleted();
    }

    @Test
    void getsMovementsForAuthenticatedUser() {
        GetMovementsByMonthRequest request = GetMovementsByMonthRequest
                .newBuilder()
                .setMonth(1)
                .setYear(2026)
                .build();

        GetMovementPerMonthDto period = new GetMovementPerMonthDto(1, 2026, 42L);

        List<Movement> movements = List.of(
                new Movement(
                    1L,
                    com.krev.finances.domain.valueobject.MovementType.EXPENSE,
                    10L,
                    LocalDate.of(2026, 1, 5),
                    null,
                    1L));

        GetMovementsByMonthResponse response = GetMovementsByMonthResponse.newBuilder().build();

        when(mapper.toPeriod(request, "1")).thenReturn(period);
        when(getMovementPerMonthUseCase.execute(period)).thenReturn(movements);
        when(mapper.toGrpc(movements)).thenReturn(response);

        Context context = Context.current().withValue(GrpcUserContext.USER_ID, "1");
        context.run(() -> service.getMovementsByMonth(request, getObserver));

        verify(getMovementPerMonthUseCase).execute(period);
        verify(getObserver).onNext(response);
        verify(getObserver).onCompleted();
    }
}
