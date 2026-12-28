package com.proj.part2.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import com.proj.part2.repository.AccountRepository;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.*;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfException;

@SecurityScheme(name="csrf", type=SecuritySchemeType.APIKEY,
    in=SecuritySchemeIn.HEADER, paramName="X-CSRF-TOKEN",
    description="GET /api/auth/csrf에서 받은 token을 입력하세요. 로그인 성공 후 새 토큰을 입력하세요. 세션 쿠키는 브라우저에서 자동 전송합니다.")
@OpenAPIDefinition(security=@SecurityRequirement(name="csrf"))
@Configuration
class SecurityConfig {
    @Bean BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService users(AccountRepository accounts) {
        return email -> accounts.findByEmail(email).map(AccountPrincipal::new)
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }

    @Bean AuthenticationManager authenticationManager(UserDetailsService users, BCryptPasswordEncoder passwords) {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/index.html", "/assets/**",
                                "/swagger-ui/**", "/swagger-ui.html",
                                "/v3/api-docs/**", "/error",
                                "/api/version", "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated())
            .logout(l -> l.disable())
            .requestCache(c -> c.disable())
            .exceptionHandling(e -> e.authenticationEntryPoint((q,r,x) -> error(r,401,"UNAUTHENTICATED"))
                .accessDeniedHandler((q,r,x) -> {
                    boolean csrf = x instanceof CsrfException;
                    var authentication = SecurityContextHolder.getContext().getAuthentication();
                    boolean anonymous = authentication == null || authentication instanceof AnonymousAuthenticationToken;
                    boolean publicAuth = q.getRequestURI().substring(q.getContextPath().length()).matches("/api/auth/(signup|login)");
                    if (csrf && anonymous && !publicAuth) error(r,401,"UNAUTHENTICATED");
                    else error(r,403,csrf ? "CSRF_INVALID" : "FORBIDDEN");
                })).build();
    }

    private static void error(HttpServletResponse r, int status, String code) throws IOException {
        r.setStatus(status);
        r.setContentType("application/json");
        r.getWriter().printf("{\"status\":%d,\"code\":\"%s\",\"message\":\"%s\"}",status,code,code);
    }
}
