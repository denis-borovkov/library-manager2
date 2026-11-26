package org.denisborovkov.librarymanager2.scheduler;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.service.ReservationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReservationScheduler {

    private final ReservationService reservationService;

    @Scheduled(fixedDelay = 60_000)
    public void processExpiredReservations() {
            reservationService.expireReservations();
    }
}