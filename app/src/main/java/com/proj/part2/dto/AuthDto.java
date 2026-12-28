package com.proj.part2.dto;

import java.io.Serializable;
import jakarta.validation.constraints.*;
import java.util.Locale;

public final class AuthDto {
    private AuthDto() {}
    public record Account(long id, String email, String name, String role) implements Serializable {}
    public record Signup(@Email @NotBlank @Size(max=254) String email, @NotNull String password,
                  @NotBlank @Size(max=50) String name) {
        public Signup { email = normalize(email); }
    }
    public record Login(@NotBlank String email, @NotNull String password) {}
    public static String normalize(String email) { return email == null ? null : email.strip().toLowerCase(Locale.ROOT); }

}
