package org.denisborovkov.librarymanager2.dto.auth;

import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

public record CurrentUserResponse(String username, Collection<? extends GrantedAuthority> authorities) {
}
