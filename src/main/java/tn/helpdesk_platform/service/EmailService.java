package tn.helpdesk_platform.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Year;

@Service
public class EmailService {
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    public EmailService(JavaMailSender mailSender, TemplateEngine templateEngine) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    public void sendWelcomeEmail(String to, String name, String email, String password) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("noreply@helpdesk.com");
            helper.setTo(to);
            helper.setSubject("Welcome to Helpdesk Platform - Your Account Credentials");

            Context context = new Context();
            context.setVariable("name", name);
            context.setVariable("email", email);
            context.setVariable("password", password);
            context.setVariable("loginUrl", "http://localhost:4200/login");
            context.setVariable("currentYear", Year.now().getValue());

            String htmlContent = templateEngine.process("welcome-email", context);
            helper.setText(htmlContent, true); // true = isHtml

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send welcome email", e);
        }
    }
    public void sendPasswordSetupEmail(String to, String name, String setupLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom("noreply@helpdesk.com");
            helper.setTo(to);
            helper.setSubject("Set Up Your Helpdesk Account Password");

            Context context = new Context();
            context.setVariable("name", name);
            context.setVariable("setupLink", setupLink);
            context.setVariable("currentYear", Year.now().getValue());

            String htmlContent = templateEngine.process("password-setup-email", context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send password setup email", e);
        }
    }
}