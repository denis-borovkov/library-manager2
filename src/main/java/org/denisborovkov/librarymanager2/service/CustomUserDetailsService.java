package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.model.CustomUserDetails;
import org.denisborovkov.librarymanager2.repository.UserAccountRepository;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;

    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String email) {
        return userAccountRepository.findByEmail(email)
                .map(CustomUserDetails::new)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Account not found")
                );
    }
}
