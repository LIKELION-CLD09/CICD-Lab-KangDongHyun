package com.proj.part2;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import com.proj.part2.repository.AccountRepository;
import com.proj.part2.domain.UserAccount;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@Profile("demo")
@Order(1)
class DemoAccountSeed implements ApplicationRunner {
    static final String ADMIN_EMAIL = "admin@liontech.test";
    private final AccountRepository accounts;
    private final Environment environment;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    DemoAccountSeed(AccountRepository accounts, Environment environment) {
        this.accounts = accounts;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed(ADMIN_EMAIL, "총무 관리자", "ADMIN", "SEED_ADMIN_PASSWORD");
        seed("employee@liontech.test", "직원 1", "USER", "SEED_USER1_PASSWORD");
        seed("employee2@liontech.test", "직원 2", "USER", "SEED_USER2_PASSWORD");
    }

    private void seed(String email, String name, String role, String passwordKey) {
        if (accounts.existsByEmail(email)) {
            return;
        }
        String password = environment.getProperty(passwordKey);
        if (!StringUtils.hasText(password)) {
            throw new IllegalStateException("Missing demo seed password: " + passwordKey);
        }
        try {
            accounts.saveAndFlush(new UserAccount(email, encoder.encode(password), name, role));
        } catch (DataIntegrityViolationException ex) {
            if (!accounts.existsByEmail(email)) throw ex;
        }
    }
}
