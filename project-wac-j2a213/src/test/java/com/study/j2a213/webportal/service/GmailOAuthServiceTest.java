package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class GmailOAuthServiceTest {

    @Test
    void refreshesAndCachesAccessTokenUsingConfiguredRefreshToken() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        GmailOAuthService service = createService(restTemplate, "refresh-token");

        server.expect(requestTo(GmailOAuthService.TOKEN_ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("refresh_token=refresh-token")))
                .andRespond(withSuccess(
                        """
                                {"access_token":"fresh-access-token","expires_in":3600}
                                """,
                        MediaType.APPLICATION_JSON));

        assertEquals("fresh-access-token", service.getAccessToken());
        assertEquals("fresh-access-token", service.getAccessToken());
        server.verify();
    }

    @Test
    void failsClearlyWhenRefreshTokenIsNotConfigured() {
        GmailOAuthService service = createService(new RestTemplate(), "");

        IllegalStateException error = assertThrows(IllegalStateException.class, service::getAccessToken);

        assertEquals("MAIL_GMAIL_REFRESH_TOKENを設定してください。", error.getMessage());
    }

    private GmailOAuthService createService(RestTemplate restTemplate, String refreshToken) {
        return new GmailOAuthService(
                restTemplate,
                "client-id",
                "client-secret",
                refreshToken);
    }
}
