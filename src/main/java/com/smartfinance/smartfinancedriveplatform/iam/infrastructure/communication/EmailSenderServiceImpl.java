package com.smartfinance.smartfinancedriveplatform.iam.infrastructure.communication;

import com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices.EmailSenderService;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.communication.dto.BrevoEmailRequest;
import com.smartfinance.smartfinancedriveplatform.iam.infrastructure.communication.dto.BrevoEmailResponse;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Transactional email service implementation for dispatching OTP verification codes via Brevo v3 HTTPS API (Port 443)
 * with graceful fallback to JavaMailSender SMTP and emulated dispatch.
 */
@Service
public class EmailSenderServiceImpl implements EmailSenderService {

    private static final Logger log = LoggerFactory.getLogger(EmailSenderServiceImpl.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final RestClient restClient;
    private final String brevoApiKey;
    private final String brevoSenderEmail;
    private final String brevoSenderName;
    private final String fromEmail;
    private final boolean allowEmulated;

    @org.springframework.beans.factory.annotation.Autowired
    public EmailSenderServiceImpl(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            ObjectProvider<RestClient.Builder> restClientBuilderProvider,
            @Value("${brevo.api-key:}") String brevoApiKey,
            @Value("${brevo.base-url:https://api.brevo.com}") String brevoBaseUrl,
            @Value("${brevo.sender-email:aldomachaccasoto@gmail.com}") String brevoSenderEmail,
            @Value("${brevo.sender-name:SmartFinance Drive}") String brevoSenderName,
            @Value("${app.mail.allow-emulated:true}") boolean allowEmulated,
            @Value("${spring.mail.username:no-reply@smartfinance.drive.pe}") String fromEmail) {
        this.mailSenderProvider = mailSenderProvider;
        this.brevoApiKey = brevoApiKey != null ? brevoApiKey.trim() : "";
        this.brevoSenderEmail = brevoSenderEmail != null && !brevoSenderEmail.isBlank() ? brevoSenderEmail.trim() : "aldomachaccasoto@gmail.com";
        this.brevoSenderName = brevoSenderName != null && !brevoSenderName.isBlank() ? brevoSenderName.trim() : "SmartFinance Drive";
        this.allowEmulated = allowEmulated;
        this.fromEmail = fromEmail;

        String baseUrl = brevoBaseUrl != null && !brevoBaseUrl.isBlank() ? brevoBaseUrl.trim() : "https://api.brevo.com";
        RestClient.Builder builder = (restClientBuilderProvider != null && restClientBuilderProvider.getIfAvailable() != null)
                ? restClientBuilderProvider.getIfAvailable()
                : RestClient.builder();
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public EmailSenderServiceImpl(ObjectProvider<JavaMailSender> mailSenderProvider, boolean allowEmulated, String fromEmail) {
        this(mailSenderProvider, null, "", "https://api.brevo.com", "aldomachaccasoto@gmail.com", "SmartFinance Drive", allowEmulated, fromEmail);
    }

    public EmailSenderServiceImpl(ObjectProvider<JavaMailSender> mailSenderProvider, boolean allowEmulated) {
        this(mailSenderProvider, allowEmulated, "no-reply@smartfinance.drive.pe");
    }

    public EmailSenderServiceImpl(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this(mailSenderProvider, true, "no-reply@smartfinance.drive.pe");
    }

    public EmailSenderServiceImpl(RestClient restClient, String brevoApiKey, String brevoSenderEmail, String brevoSenderName) {
        this.mailSenderProvider = null;
        this.restClient = restClient;
        this.brevoApiKey = brevoApiKey != null ? brevoApiKey.trim() : "";
        this.brevoSenderEmail = brevoSenderEmail != null ? brevoSenderEmail.trim() : "aldomachaccasoto@gmail.com";
        this.brevoSenderName = brevoSenderName != null ? brevoSenderName.trim() : "SmartFinance Drive";
        this.allowEmulated = true;
        this.fromEmail = "no-reply@smartfinance.drive.pe";
    }

    @Override
    public void sendCorporateVerificationOtp(String toEmail, String recipientName, String entityName, String otpCode, int expirationMinutes) {
        log.info("Sending B2B corporate OTP verification code to [{}] for entity [{}] (expires in {}m)",
                toEmail, entityName, expirationMinutes);

        String subject = "SmartFinance Drive - Código de Verificación Corporativa B2B";
        String htmlBody = buildHtmlBody(recipientName, entityName, otpCode, expirationMinutes);

        if (dispatchViaBrevo(toEmail, recipientName, subject, htmlBody)) {
            return;
        }

        dispatchViaSmtp(toEmail, subject, htmlBody);
    }

    @Override
    public void sendEmailVerificationOtp(String toEmail, String otpCode, int expirationMinutes) {
        log.info("Sending Email OTP verification code to [{}] (expires in {}m)", toEmail, expirationMinutes);

        String subject = "SmartFinance Drive - Código de Verificación de Correo";
        String htmlBody = buildHtmlBodyForEmailVerification(otpCode, expirationMinutes);

        if (dispatchViaBrevo(toEmail, toEmail, subject, htmlBody)) {
            return;
        }

        dispatchViaSmtp(toEmail, subject, htmlBody);
    }

    @Override
    public void sendNotificationEmail(String toEmail, String subject, String htmlBody) {
        log.info("Sending notification email [{}] to [{}]", subject, toEmail);
        if (dispatchViaBrevo(toEmail, toEmail, subject, htmlBody)) {
            return;
        }
        dispatchViaSmtp(toEmail, subject, htmlBody);
    }

    private boolean dispatchViaBrevo(String toEmail, String recipientName, String subject, String htmlBody) {
        if (brevoApiKey.isBlank()) {
            return false;
        }

        try {
            String targetName = recipientName != null && !recipientName.isBlank() ? recipientName : toEmail;
            BrevoEmailRequest payload = new BrevoEmailRequest(
                    new BrevoEmailRequest.BrevoSender(brevoSenderName, brevoSenderEmail),
                    List.of(new BrevoEmailRequest.BrevoRecipient(toEmail, targetName)),
                    subject,
                    htmlBody
            );

            log.info("Dispatching email OTP to [{}] via Brevo HTTPS REST API", toEmail);

            BrevoEmailResponse response = restClient.post()
                    .uri("/v3/smtp/email")
                    .header("api-key", brevoApiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(BrevoEmailResponse.class);

            if (response != null && response.messageId() != null) {
                log.info("Email verification OTP successfully dispatched via Brevo HTTPS API (messageId: {}) to [{}]",
                        response.messageId(), toEmail);
                return true;
            }
            log.warn("Received empty messageId from Brevo API for [{}]", toEmail);
            return false;
        } catch (Exception e) {
            log.error("Failed to dispatch email via Brevo HTTPS API to [{}]: {}", toEmail, e.getMessage());
            return false;
        }
    }

    private void dispatchViaSmtp(String toEmail, String subject, String htmlBody) {
        JavaMailSender mailSender = mailSenderProvider != null ? mailSenderProvider.getIfAvailable() : null;
        if (mailSender == null) {
            if (allowEmulated) {
                log.info("JavaMailSender is not configured. Emulated email OTP dispatch for [{}]", toEmail);
                return;
            }
            log.error("JavaMailSender is not configured and email emulation is disabled. Failed to dispatch OTP to [{}]", toEmail);
            throw new IllegalStateException("iam.error.email.serviceUnavailable");
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            mailSender.send(message);
            log.info("Verification OTP email successfully dispatched via SMTP to [{}]", toEmail);
        } catch (MessagingException | RuntimeException e) {
            log.error("Failed to dispatch email via SMTP to [{}]: {}", toEmail, e.getMessage());
            throw new RuntimeException("iam.error.email.dispatchFailed", e);
        }
    }

    private String buildHtmlBodyForEmailVerification(String otpCode, int expirationMinutes) {
        String preheader = "Tu código de verificación es " + otpCode + ". Válido por " + expirationMinutes + " minutos.";
        String introHtml = "Recibimos una solicitud para verificar tu dirección de correo electrónico en <strong>SmartFinance Drive</strong>. "
                + "Ingresa el siguiente código de verificación para continuar. Este código es válido por <strong>"
                + expirationMinutes + " minutos</strong>.";
        return buildOtpEmailTemplate(preheader, "Verifica tu correo electrónico", introHtml, otpCode);
    }

    private String buildHtmlBody(String recipientName, String entityName, String otpCode, int expirationMinutes) {
        String greeting = (recipientName != null && !recipientName.isBlank()) ? recipientName : "Representante Corporativo";
        String preheader = "Tu código de verificación corporativa es " + otpCode + ". Válido por " + expirationMinutes + " minutos.";
        String introHtml = "Estimado(a) <strong>" + greeting + "</strong>, se solicitó la validación institucional para <strong>"
                + entityName + "</strong>. Ingresa el siguiente código de verificación para completar el proceso. "
                + "Este código es válido por <strong>" + expirationMinutes + " minutos</strong>.";
        return buildOtpEmailTemplate(preheader, "Verificación de identidad corporativa", introHtml, otpCode);
    }

    private String buildOtpEmailTemplate(String preheader, String heading, String introHtml, String otpCode) {
        return """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <meta http-equiv="X-UA-Compatible" content="IE=edge">
                    <title>%s</title>
                    <style>
                        body, table, td, a { -webkit-text-size-adjust: 100%%; -ms-text-size-adjust: 100%%; }
                        table, td { mso-table-lspace: 0pt; mso-table-rspace: 0pt; }
                        table { border-collapse: collapse !important; }
                        @media screen and (max-width: 600px) {
                            .email-container { width: 100%% !important; }
                            .content-cell { padding: 24px !important; }
                            .otp-code { font-size: 30px !important; letter-spacing: 6px !important; }
                        }
                    </style>
                </head>
                <body style="margin: 0; padding: 0; background-color: #f4f4f7; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;">
                    <div style="display: none; font-size: 1px; color: #f4f4f7; line-height: 1px; max-height: 0px; max-width: 0px; opacity: 0; overflow: hidden; mso-hide: all;">
                        %s
                    </div>
                    <table border="0" cellpadding="0" cellspacing="0" width="100%%" style="background-color: #f4f4f7; table-layout: fixed;">
                        <tr>
                            <td align="center" style="padding: 40px 16px;">
                                <table border="0" cellpadding="0" cellspacing="0" width="560" class="email-container" style="background-color: #ffffff; border-radius: 8px; border: 1px solid #eaedf1;">
                                    <tr>
                                        <td align="left" style="padding: 32px 40px 16px 40px; border-bottom: 1px solid #f1f5f9;">
                                            <span style="font-size: 18px; font-weight: 700; color: #111827; letter-spacing: -0.3px;">SmartFinance Drive</span>
                                        </td>
                                    </tr>
                                    <tr>
                                        <td class="content-cell" style="padding: 28px 40px 32px 40px;">
                                            <table border="0" cellpadding="0" cellspacing="0" width="100%%">
                                                <tr>
                                                    <td style="color: #111827; font-size: 20px; font-weight: 600; line-height: 28px; padding-bottom: 12px; letter-spacing: -0.2px;">
                                                        %s
                                                    </td>
                                                </tr>
                                                <tr>
                                                    <td style="color: #4b5563; font-size: 15px; line-height: 24px; padding-bottom: 24px;">
                                                        %s
                                                    </td>
                                                </tr>
                                                <tr>
                                                    <td align="center" style="padding-bottom: 24px;">
                                                        <table border="0" cellpadding="0" cellspacing="0" width="100%%" style="background-color: #f9fafb; border: 1px solid #e5e7eb; border-radius: 6px;">
                                                            <tr>
                                                                <td align="center" class="otp-code" style="padding: 22px 12px; font-family: SFMono-Regular, Consolas, 'Liberation Mono', Menlo, Courier, monospace; font-size: 34px; font-weight: 700; color: #111827; letter-spacing: 8px;">
                                                                    %s
                                                                </td>
                                                            </tr>
                                                        </table>
                                                    </td>
                                                </tr>
                                                <tr>
                                                    <td style="color: #6b7280; font-size: 13px; line-height: 20px; border-top: 1px solid #f1f5f9; padding-top: 18px;">
                                                        Si no solicitaste este código, puedes ignorar este mensaje de forma segura. Por tu seguridad, nunca compartas este código con terceros.
                                                    </td>
                                                </tr>
                                            </table>
                                        </td>
                                    </tr>
                                </table>
                                <table border="0" cellpadding="0" cellspacing="0" width="560" class="email-container">
                                    <tr>
                                        <td align="center" style="padding: 20px 0; color: #9ca3af; font-size: 12px; line-height: 18px;">
                                            &copy; 2026 SmartFinance Drive. Todos los derechos reservados.
                                        </td>
                                    </tr>
                                </table>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """.formatted(heading, preheader, heading, introHtml, otpCode);
    }
}
