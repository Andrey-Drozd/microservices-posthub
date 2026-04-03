package com.posthub.iamservice.service;

import com.posthub.iamservice.model.entity.RefreshToken;
import com.posthub.iamservice.model.entity.User;

public interface RefreshTokenService {

    RefreshToken generateUpdateRefreshTokenByUser(User user);

    RefreshToken validateRefreshTokenByToken(String refreshToken);
}
