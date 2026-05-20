package com.staffsync.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final SesClient sesClient;

    @Value("${aws.ses.from-email}")
    private String fromEmail;

    @Value("${aws.ses.from-name}")
    private String fromName;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    /**
     * Sends an email asynchronously via AWS SES.
     * Failures are logged but never propagated — email is best-effort.
     */
    @Async
    public void send(String toEmail, String subject, String htmlBody) {
        try {
            SendEmailRequest request = SendEmailRequest.builder()
                    .source(fromName + " <" + fromEmail + ">")
                    .destination(Destination.builder().toAddresses(toEmail).build())
                    .message(Message.builder()
                            .subject(Content.builder().data(subject).charset("UTF-8").build())
                            .body(Body.builder()
                                    .html(Content.builder().data(htmlBody).charset("UTF-8").build())
                                    .build())
                            .build())
                    .build();

            sesClient.sendEmail(request);
            log.info("Email sent to {}: {}", toEmail, subject);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
        }
    }

    public void sendWelcomeEmail(String toEmail, String firstName, String employeeId, String tempPassword) {
        String subject = "Welcome to StaffSync — Your Account is Ready";
        String body = """
                <div style="font-family:Arial,sans-serif;max-width:600px;margin:auto">
                  <h2 style="color:#2563eb">Welcome to StaffSync, %s!</h2>
                  <p>Your employee account has been created. Here are your login details:</p>
                  <table style="border-collapse:collapse;width:100%%">
                    <tr><td style="padding:8px;font-weight:bold">Employee ID</td><td style="padding:8px">%s</td></tr>
                    <tr><td style="padding:8px;font-weight:bold">Email</td><td style="padding:8px">%s</td></tr>
                    <tr><td style="padding:8px;font-weight:bold">Temporary Password</td><td style="padding:8px">%s</td></tr>
                  </table>
                  <p style="margin-top:1.5rem">
                    <a href="%s/login" style="background:#2563eb;color:white;padding:10px 20px;border-radius:6px;text-decoration:none">
                      Login to StaffSync
                    </a>
                  </p>
                  <p style="color:#64748b;font-size:0.85rem;margin-top:1rem">
                    Please change your password immediately after first login.
                  </p>
                </div>
                """.formatted(firstName, employeeId, toEmail, tempPassword, frontendUrl);
        send(toEmail, subject, body);
    }

    public void sendPasswordResetEmail(String toEmail, String firstName, String resetToken) {
        String subject = "StaffSync — Password Reset Request";
        String resetLink = frontendUrl + "/reset-password?token=" + resetToken;
        String body = """
                <div style="font-family:Arial,sans-serif;max-width:600px;margin:auto">
                  <h2 style="color:#2563eb">Password Reset</h2>
                  <p>Hi %s, you requested a password reset. Click the link below:</p>
                  <p style="margin-top:1.5rem">
                    <a href="%s" style="background:#2563eb;color:white;padding:10px 20px;border-radius:6px;text-decoration:none">
                      Reset Password
                    </a>
                  </p>
                  <p style="color:#64748b;font-size:0.85rem;margin-top:1rem">
                    This link expires in 1 hour. If you didn't request this, ignore this email.
                  </p>
                </div>
                """.formatted(firstName, resetLink);
        send(toEmail, subject, body);
    }

    public void sendLeaveStatusEmail(String toEmail, String firstName,
                                      String leaveType, String status, String remarks) {
        String subject = "Leave Request " + status + " — StaffSync";
        String color   = status.equals("APPROVED") ? "#16a34a" : "#dc2626";
        String body    = """
                <div style="font-family:Arial,sans-serif;max-width:600px;margin:auto">
                  <h2 style="color:%s">Leave Request %s</h2>
                  <p>Hi %s, your <strong>%s</strong> leave request has been <strong>%s</strong>.</p>
                  %s
                  <p style="margin-top:1rem">
                    <a href="%s/leave" style="background:#2563eb;color:white;padding:10px 20px;border-radius:6px;text-decoration:none">
                      View Details
                    </a>
                  </p>
                </div>
                """.formatted(
                    color, status, firstName, leaveType, status.toLowerCase(),
                    remarks != null ? "<p><strong>Remarks:</strong> " + remarks + "</p>" : "",
                    frontendUrl
                );
        send(toEmail, subject, body);
    }
}
