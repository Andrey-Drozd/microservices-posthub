package com.posthub.iamservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.Base64;

@SpringBootTest(properties = {
		"security.gateway.internal-header-value=test-gateway-internal-key",
		"GATEWAY_INTERNAL_HEADER_VALUE=test-gateway-internal-key"
})
class IamServiceApplicationTests {

	static final String TEST_JWT_SECRET = Base64.getEncoder()
			.encodeToString("iam-service-application-test-secret-0123456789".getBytes());

	@DynamicPropertySource
	static void registerProperties(DynamicPropertyRegistry registry) {
		registry.add("security.jwt.secret", () -> TEST_JWT_SECRET);
	}

	@Test
	void contextLoads() {
	}

}
