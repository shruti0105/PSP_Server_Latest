package com.billion_dollor_company.Bank_Server.service.impl;

import com.billion_dollor_company.Bank_Server.service.interfaces.EmailService;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    public EmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendDebitEmail(String email,
                               String name,
                               String amount,
                               String balance) {

        try {

            SimpleMailMessage message = new SimpleMailMessage();

            message.setTo(email);
            message.setSubject("Debit Transaction Alert");

            String body = "Hello " + name + ",\n\n"
                    + "Your account has been DEBITED.\n"
                    + "Amount: ₹" + amount + "\n"
                    + "Available Balance: ₹" + balance + "\n\n"
                    + "If you did not authorize this transaction, please contact support.";

            message.setText(body);

            mailSender.send(message);

        } catch (Exception e) {
            System.out.println("Email sending failed: " + e.getMessage());
        }
    }

    @Override
    public void sendCreditEmail(String email,
                                String name,
                                String amount,
                                String balance) {

        try {

            SimpleMailMessage message = new SimpleMailMessage();

            message.setTo(email);
            message.setSubject("Credit Transaction Alert");

            String body = "Hello " + name + ",\n\n"
                    + "Your account has been CREDITED.\n"
                    + "Amount: ₹" + amount + "\n"
                    + "Available Balance: ₹" + balance + "\n\n"
                    + "Thank you for using our payment service.";

            message.setText(body);

            mailSender.send(message);

        } catch (Exception e) {
            System.out.println("Email sending failed: " + e.getMessage());
        }
    }
}
