package com.billion_dollor_company.Bank_Server.service.interfaces;

public interface SMSService {

    void sendDebitSMS(String toPhoneNumber, String amount, String txnId);

    void sendCreditSMS(String toPhoneNumber, String amount, String txnId);

}

