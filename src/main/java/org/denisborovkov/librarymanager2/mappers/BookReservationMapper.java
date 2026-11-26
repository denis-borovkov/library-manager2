package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.dto.reservation.ReservationDTO;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BookReservationMapper {
    ReservationDTO toDTO(BookReservation bookReservation);
}
