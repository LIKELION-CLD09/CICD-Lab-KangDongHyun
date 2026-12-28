package com.proj.part2.security;

import com.proj.part2.domain.UserAccount;
import com.proj.part2.dto.AuthDto.Account;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import java.util.List;

public final class AccountPrincipal extends User {
    private final Account account;

    public AccountPrincipal(UserAccount user) {
        super(user.getEmail(), user.getPasswordHash(), List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
        account = new Account(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }

    public Account getAccount() { return account; }
}
