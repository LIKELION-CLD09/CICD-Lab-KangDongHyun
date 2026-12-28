package com.proj.part2.service;

import com.proj.part2.dto.AuthDto.*;
import com.proj.part2.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import org.springframework.dao.DataIntegrityViolationException;
import com.proj.part2.domain.UserAccount;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class AuthService {
    private final AccountRepository accounts;
    private final BCryptPasswordEncoder passwords;
    public AuthService(AccountRepository accounts, BCryptPasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
    }
    public Account signup( Signup input) {
        int bytes = input.password().getBytes(StandardCharsets.UTF_8).length;
        if (bytes < 8 || bytes > 72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"VALIDATION_ERROR");
        try {
            return account(accounts.saveAndFlush(new UserAccount(input.email(), passwords.encode(input.password()), input.name().strip(), "USER")));
        } catch (DataIntegrityViolationException e) { throw new ResponseStatusException(HttpStatus.CONFLICT,"EMAIL_DUPLICATED"); }

    }

    private Account account(UserAccount user) {
        return new Account(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
