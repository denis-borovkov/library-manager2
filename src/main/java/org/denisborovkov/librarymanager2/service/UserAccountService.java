package org.denisborovkov.librarymanager2.service;

import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.repository.UserAccountRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;

}

