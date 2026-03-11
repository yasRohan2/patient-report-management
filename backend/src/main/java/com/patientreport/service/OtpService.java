package com.patientreport.service;

import com.patientreport.model.OtpVerification;
import com.patientreport.repository.OtpRepository;

import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.logging.Logger;

@Service
public class OtpService {

    private static final Logger logger = Logger.getLogger(OtpService.class.getName());

    @Autowired private OtpRepository otpRepository;
    @Autowired private JavaMailSender mailSender;

    @Value("${otp.expiry.minutes}")
    private int otpExpiryMinutes;

    public void generateAndSendOtp(String email) {
        otpRepository.findTopByEmailAndUsedFalseOrderByCreatedAtDesc(email)
                .ifPresent(otp -> { otp.setUsed(true); otpRepository.save(otp); });

        String otpCode = String.format("%06d", new SecureRandom().nextInt(999999));

        OtpVerification otpVerification = new OtpVerification();
        otpVerification.setEmail(email);
        otpVerification.setOtp(otpCode);
        otpVerification.setExpiresAt(LocalDateTime.now().plusMinutes(otpExpiryMinutes));
        otpVerification.setUsed(false);

        otpRepository.save(otpVerification);
        try {
            sendOtpEmail(email, otpCode);
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        logger.info("OTP sent to " + email);
    }

    public boolean verifyOtp(String email, String inputOtp) {
        return otpRepository
                .findTopByEmailAndUsedFalseOrderByCreatedAtDesc(email)
                .map(otp -> {
                    if (otp.isExpired()) { logger.warning("OTP expired for " + email); return false; }
                    if (!otp.getOtp().equals(inputOtp)) { logger.warning("Invalid OTP for " + email); return false; }
                    otp.setUsed(true);
                    otpRepository.save(otp);
                    return true;
                })
                .orElse(false);
    }

    // private void sendOtpEmail(String toEmail, String otp) {
    //     SimpleMailMessage message = new SimpleMailMessage();
    //     message.setTo(toEmail);
    //     message.setSubject("Your Login OTP - Patient Report Management");
    //     message.setText("Hello,\n\nYour OTP is: " + otp + "\n\nValid for " + otpExpiryMinutes + " minutes.\n\nDo not share this OTP.");
    //     mailSender.send(message);
    // }
    private void sendOtpEmail(String toEmail, String otp) throws Exception {

    MimeMessage message = mailSender.createMimeMessage();
    MimeMessageHelper helper = new MimeMessageHelper(message, false);

    helper.setTo(toEmail);

    helper.setSubject("Your Login OTP - Patient Report Management");

    // Set sender email + sender name
    helper.setFrom("rohanshinde.scoe.it@gmail.com", "Patient Report Management System");

    helper.setText(
            "Hello,\n\n" +
            "Your OTP is: " + otp + " for Patient Report Management\n\n" +
            "Valid for " + otpExpiryMinutes + " minutes.\n\n" +
            "Do not share this OTP."
    );

    mailSender.send(message);
}

    @Scheduled(fixedRate = 3600000)
    public void cleanupExpiredOtps() {
        otpRepository.deleteExpiredOtps(LocalDateTime.now());
        logger.info("Cleaned up expired OTPs");
    }
}
