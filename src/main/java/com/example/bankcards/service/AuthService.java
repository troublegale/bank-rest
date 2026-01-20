package com.example.bankcards.service;

import com.example.bankcards.dto.*;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.InvalidRefreshTokenException;
import com.example.bankcards.security.JwtManager;
import com.example.bankcards.security.UserService;
import com.example.bankcards.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@JBossLog
public class AuthService {

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final AuthenticationManager authenticationManager;
    private final JwtManager jwtManager;

    @Transactional
    public TokenResponse register(RegistrationRequest registrationRequest) {
        log.infof("auth.register attempt email=%s", MaskUtil.maskEmail(registrationRequest.email()));

        User user = userService.createUser(registrationRequest);
        String jwt = jwtManager.generateToken(user);
        String refreshToken = refreshTokenService.getRefreshToken(user);

        log.infof("auth.register success userId=%d roles=%s",
                user.getId(),
                user.getRoles().stream().map(Role::getName).toList());

        return new TokenResponse(jwt, refreshToken);
    }

    @Transactional
    public TokenResponse login(AuthRequest authRequest) {
        String email = authRequest.email();
        log.infof("auth.login attempt email=%s", MaskUtil.maskEmail(email));

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, authRequest.password()));
        } catch (AuthenticationException ex) {
            log.warnf(ex, "auth.login failed email=%s", MaskUtil.maskEmail(email));
            throw ex;
        }

        User user = userService.getByEmail(email);
        String jwt = jwtManager.generateToken(user);
        String refreshToken = refreshTokenService.getRefreshToken(user);

        log.infof("auth.login success userId=%d", user.getId());

        return new TokenResponse(jwt, refreshToken);
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest refreshRequest) {
        String raw = refreshRequest.refreshToken();
        log.infof("auth.refresh attempt token=%s", MaskUtil.maskToken(raw));

        UUID uuidToken;
        try {
            uuidToken = UUID.fromString(raw);
        } catch (Exception e) {
            log.warn("auth.refresh failed: invalid token format");
            throw new InvalidRefreshTokenException();
        }

        User user = refreshTokenService.getUserByRefreshToken(uuidToken);
        String jwt = jwtManager.generateToken(user);
        String refreshToken = uuidToken.toString();

        log.infof("auth.refresh success userId=%d", user.getId());

        return new TokenResponse(jwt, refreshToken);
    }

    @Transactional
    public void logout() {
        User user = userService.getCurrentUser();
        log.infof("auth.logout attempt userId=%d", user.getId());

        refreshTokenService.deleteByUser(user);

        log.infof("auth.logout success userId=%d", user.getId());
    }

    @Transactional
    public UserResponse getCurrentUserInfo() {
        User user = userService.getCurrentUser();
        log.debugf("auth.me userId=%d", user.getId());

        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRoles().stream().map(Role::getName).toList()
        );
    }

}
