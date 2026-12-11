package com.study.j2a213.webportal;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import com.study.j2a213.webportal.service.GmailApiResetMailSender;
import com.study.j2a213.webportal.service.GmailOAuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("gmail")
class GmailProfileContextTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void loadsGmailOAuthAndSenderWithoutOtherMailProfiles() {
        assertNotNull(applicationContext.getBean(GmailOAuthService.class));
        assertNotNull(applicationContext.getBean(GmailApiResetMailSender.class));
    }
}
