package com.smartfinance.smartfinancedriveplatform.iam.application.outboundservices;

/**
 * Outbound service interface for sending transactional emails.
 */
public interface EmailSenderService {

    /**
     * Sends a 6-digit corporate verification OTP code to the specified institutional email address.
     *
     * @param toEmail           The destination corporate email address.
     * @param recipientName     The name or username of the recipient.
     * @param entityName        The legal name of the financial entity or dealership.
     * @param otpCode           The 6-digit verification code.
     * @param expirationMinutes Minutes until the code expires.
     */
    void sendCorporateVerificationOtp(String toEmail, String recipientName, String entityName, String otpCode, int expirationMinutes);

    /**
     * Sends a 6-digit email OTP verification code to any user email address.
     *
     * @param toEmail           The destination email address.
     * @param otpCode           The 6-digit verification code.
     * @param expirationMinutes Minutes until the code expires.
     */
    void sendEmailVerificationOtp(String toEmail, String otpCode, int expirationMinutes);

    /**
     * Sends a general transactional notification email (reminders, weekly digests).
     */
    default void sendNotificationEmail(String toEmail, String subject, String htmlBody) {
        // Default no-op for legacy test doubles
    }
}
