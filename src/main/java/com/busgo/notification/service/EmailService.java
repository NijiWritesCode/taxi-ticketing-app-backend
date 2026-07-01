package com.busgo.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class EmailService {

    public void sendEmail(String to, String subject, String body) {
        log.info("Sending email to {} with subject '{}'", to, subject);
        // Implementation for JavaMailSender or external provider goes here
    }
}
