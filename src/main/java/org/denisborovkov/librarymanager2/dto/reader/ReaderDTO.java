package org.denisborovkov.librarymanager2.dto.reader;

import java.util.UUID;

public record ReaderDTO(UUID id, String firstName, String lastName, String email) {
}
