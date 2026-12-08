package org.denisborovkov.librarymanager2.controller;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.service.ReservationService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;
}
