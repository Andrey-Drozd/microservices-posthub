package com.posthub.iamservice.service;

import com.posthub.iamservice.model.dto.user.UserProfileDTO;
import com.posthub.iamservice.model.entity.RefreshToken;
import com.posthub.iamservice.model.request.user.LoginRequest;
import com.posthub.iamservice.model.request.user.RegistrationUserRequest;
import com.posthub.iamservice.model.response.IamResponse;

public interface AuthService {

    IamResponse<UserProfileDTO> login(LoginRequest loginRequest);

    IamResponse<UserProfileDTO> refreshAccessToken(String refreshToken);

    IamResponse<UserProfileDTO> registrationUser(RegistrationUserRequest request);
}
