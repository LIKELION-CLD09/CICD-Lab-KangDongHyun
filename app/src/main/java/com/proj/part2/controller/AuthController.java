package com.proj.part2.controller;

import com.proj.part2.dto.AuthDto.*;
import com.proj.part2.service.AuthService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.proj.part2.dto.AuthDto;
import com.proj.part2.security.AccountPrincipal;
import java.nio.charset.StandardCharsets;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService service;

    private final AuthenticationManager authenticationManager;

    public AuthController(AuthService service, AuthenticationManager authenticationManager) {
        this.service = service;
        this.authenticationManager = authenticationManager;
    }
    @GetMapping("/csrf") Map<String,String> csrf(CsrfToken token) {
        return Map.of("token",token.getToken(),"headerName",token.getHeaderName());
    }
    @PostMapping("/signup") @ResponseStatus(HttpStatus.CREATED)
    Account signup(@Valid @RequestBody Signup input) {
        return service.signup(input);
    }

    @PostMapping("/login") Account login(@Valid @RequestBody Login input,HttpServletRequest req,HttpServletResponse res) {
        Authentication authentication;
        try {
            if (input.password().getBytes(StandardCharsets.UTF_8).length > 72)
                throw new BadCredentialsException("Password exceeds BCrypt limit");
            authentication = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                AuthDto.normalize(input.email()), input.password()));
        } catch (BadCredentialsException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        }
        if (req.getSession(false) != null) req.changeSessionId();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, req, res);
        new HttpSessionCsrfTokenRepository().saveToken(null,req,res);
        return ((AccountPrincipal) authentication.getPrincipal()).getAccount();
    }
    @GetMapping("/me") Account me(@AuthenticationPrincipal(expression = "account") Account account) { return account; }
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest req) { req.getSession().invalidate(); SecurityContextHolder.clearContext(); }
}
