package com.posthub.iamservice.service.impl;

import com.posthub.iamservice.model.constants.ApiErrorMessage;
import com.posthub.iamservice.model.entity.RefreshToken;
import com.posthub.iamservice.model.entity.User;
import com.posthub.iamservice.model.exception.NotFoundException;
import com.posthub.iamservice.repository.RefreshTokenRepository;
import com.posthub.iamservice.service.RefreshTokenService;
import com.posthub.iamservice.utils.ApiUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Override
    public RefreshToken generateUpdateRefreshTokenByUser(User user) {

        return refreshTokenRepository.findByUserId(user.getId())
                .map(refreshToken -> {
                    refreshToken.setCreated(LocalDateTime.now());
                    refreshToken.setToken(ApiUtils.generateUuidWithoutDash());

                    return refreshTokenRepository.save(refreshToken);
                })

                .orElseGet(() -> {
                    RefreshToken newToken = new RefreshToken();

                    newToken.setUser(user);
                    newToken.setCreated(LocalDateTime.now());
                    newToken.setToken(ApiUtils.generateUuidWithoutDash());

                    return refreshTokenRepository.save(newToken);
                });
    }

    @Override
    public RefreshToken validateRefreshTokenByToken(String requestRefreshToken) {

        RefreshToken refreshToken = refreshTokenRepository.findByToken(requestRefreshToken)
                .orElseThrow(() -> new NotFoundException(ApiErrorMessage.NOT_FOUND_REFRESH_TOKEN.getMessage()));

        refreshToken.setCreated(LocalDateTime.now());
        refreshToken.setToken(ApiUtils.generateUuidWithoutDash());

        return refreshTokenRepository.save(refreshToken);
    }
}
