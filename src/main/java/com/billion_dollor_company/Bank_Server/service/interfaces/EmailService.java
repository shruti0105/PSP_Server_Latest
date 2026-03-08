package com.billion_dollor_company.Bank_Server.service.interfaces;

public interface EmailService {

    void sendDebitEmail(String email,
                        String name,
                        String amount,
                        String balance);

    void sendCreditEmail(String email,
                         String name,
                         String amount,
                         String balance);
}
