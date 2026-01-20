package com.example.bankcards.service;

import com.example.bankcards.entity.RefreshToken;
import com.example.bankcards.entity.User;
import com.example.bankcards.exception.InvalidRefreshTokenException;
import com.example.bankcards.repository.RefreshTokenRepository;
import com.example.bankcards.util.MaskUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@JBossLog
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepo;

    @Value("${jwt.refresh-lifetime}")
    private Duration lifetime;

    @Transactional
    public String getRefreshToken(User user) {
        Long userId = safeUserId(user);
        log.debugf("refreshToken.getOrCreate attempt userId=%s", userId);

        Optional<RefreshToken> existingToken = refreshTokenRepo.findByUser(user);
        if (existingToken.isPresent()) {
            String token = existingToken.get().getToken().toString();
            log.infof("refreshToken.reuse userId=%s token=%s", userId, MaskUtil.maskToken(token));
            return token;
        }

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID())
                .expiresAt(new Date(System.currentTimeMillis() + lifetime.toMillis()))
                .build();

        refreshTokenRepo.save(refreshToken);

        String token = refreshToken.getToken().toString();
        log.infof("refreshToken.created userId=%s token=%s expiresAt=%tc",
                userId, MaskUtil.maskToken(token), refreshToken.getExpiresAt());

        return token;
    }

    @Transactional
    public User getUserByRefreshToken(UUID uuidToken) {
        log.debugf("refreshToken.resolve attempt token=%s", MaskUtil.maskToken(uuidToken));

        RefreshToken token = refreshTokenRepo.findByToken(uuidToken).orElseThrow(() -> {
            log.warnf("refreshToken.resolve failed: not found token=%s", MaskUtil.maskToken(uuidToken));
            return new InvalidRefreshTokenException();
        });

        Date now = new Date();
        if (now.after(token.getExpiresAt())) {
            Long userId = safeUserId(token.getUser());
            log.infof("refreshToken.resolve expired token=%s userId=%s expiresAt=%tc now=%tc -> deleting",
                    MaskUtil.maskToken(uuidToken), userId, token.getExpiresAt(), now);

            refreshTokenRepo.delete(token);
            throw new InvalidRefreshTokenException();
        }

        Long userId = safeUserId(token.getUser());
        log.infof("refreshToken.resolve success token=%s userId=%s", MaskUtil.maskToken(uuidToken), userId);

        return token.getUser();
    }

    @Transactional
    public void deleteByUser(User user) {
        Long userId = safeUserId(user);
        log.infof("refreshToken.deleteByUser attempt userId=%s", userId);

        refreshTokenRepo.deleteByUser(user);

        log.infof("refreshToken.deleteByUser success userId=%s", userId);
    }

    private static Long safeUserId(User user) {
        return user != null ? user.getId() : null;
    }

}
