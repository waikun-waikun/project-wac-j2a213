package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.Optional;
import java.util.Properties;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.repository.UserRepository;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class GmailApiResetMailSenderTest {

    @Test
    void sendsBase64UrlMimeMessageToGmailApi() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        GmailOAuthService oauthService = org.mockito.Mockito.mock(GmailOAuthService.class);
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        when(oauthService.getAccessToken()).thenReturn("access-token");
        when(userRepository.findEnabledUserByEmail("recipient@example.com"))
                .thenReturn(Optional.of(new UserData(
                        "user-id", "****", "Example User", "recipient@example.com", "STUDENT", true)));

        server.expect(requestTo("https://gmail.googleapis.com/gmail/v1/users/me/messages/send"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andExpect(request -> {
                    try {
                        assertTrue(request.getBody() instanceof ByteArrayOutputStream);
                        byte[] bodyBytes = ((ByteArrayOutputStream) request.getBody()).toByteArray();
                        var body = new ObjectMapper().readTree(bodyBytes);
                        String rawMessage = body.path("raw").asText();
                        byte[] mimeBytes = Base64.getUrlDecoder().decode(rawMessage);
                        MimeMessage mimeMessage = new MimeMessage(
                                Session.getInstance(new Properties()), new ByteArrayInputStream(mimeBytes));
                        InternetAddress recipient = (InternetAddress) mimeMessage
                                .getRecipients(Message.RecipientType.TO)[0];
                        assertEquals("recipient@example.com", recipient.getAddress());
                        String content = mimeMessage.getContent().toString();
                        assertTrue(content.contains("こんにちは、Example Userさん。"));
                        assertTrue(content.contains("http://localhost:8080/reset?token=raw-token"));
                    } catch (IOException | jakarta.mail.MessagingException e) {
                        throw new AssertionError(e);
                    }
                })
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        GmailApiResetMailSender sender = new GmailApiResetMailSender(
                restTemplate,
                oauthService,
                "sender@gmail.com",
                "http://localhost:8080/reset",
                userRepository);

        sender.sendResetLink("recipient@example.com", "raw-token", 30);

        server.verify();
    }
}
