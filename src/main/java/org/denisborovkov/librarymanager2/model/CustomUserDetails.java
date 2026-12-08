package org.denisborovkov.librarymanager2.model;

import lombok.Getter;
import org.denisborovkov.librarymanager2.enums.UserRole;
import org.denisborovkov.librarymanager2.enums.ReaderStatus;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class CustomUserDetails implements UserDetails {

    private final UUID id;
    private final String username;
    private final String password;
    private final ReaderStatus readerStatus;
    private final UserRole userRole;

    public CustomUserDetails(UserAccount userAccount) {
        this.id = userAccount.getId();
        this.username = userAccount.getEmail();
        this.password = userAccount.getPassword();
        this.readerStatus = userAccount.getReaderStatus();
        this.userRole = userAccount.getRole();
    }

    @Override
    @NullMarked
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority("ROLE_" + userRole.name())
        );
    }

    @Override
    public boolean isEnabled() {
        return readerStatus == ReaderStatus.ACTIVE;
    }
}
