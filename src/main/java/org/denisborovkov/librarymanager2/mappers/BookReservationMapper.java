package org.denisborovkov.librarymanager2.mappers;

import org.denisborovkov.librarymanager2.dto.reservation.ReservationDTO;
import org.denisborovkov.librarymanager2.model.BookReservation;
import org.denisborovkov.librarymanager2.config.MappingConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MappingConfig.class)
public interface BookReservationMapper {
    @Mapping(target = "bookCopyId", source = "bookCopy.id")
    @Mapping(target = "status", source = "reservationStatus")
    ReservationDTO toDTO(BookReservation bookReservation);
}
