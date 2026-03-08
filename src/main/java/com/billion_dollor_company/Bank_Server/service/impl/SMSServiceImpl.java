package com.billion_dollor_company.Bank_Server.service.impl;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.billion_dollor_company.Bank_Server.service.interfaces.SMSService;


@Service
public class SMSServiceImpl implements SMSService {

        @Value("${twilio.account.sid}")
        private String accountSid;

        @Value("${twilio.auth.token}")
        private String authToken;

        @Value("${twilio.phone.number}")
        private String fromNumber;

        @PostConstruct
        public void init() {
            Twilio.init(accountSid, authToken);
        }
        @Async
        @Override
        public void sendDebitSMS(String toPhoneNumber, String amount, String txnId) {

            String messageBody =
                    "₹" + amount +
                            " debited from your account. Txn ID: " + txnId;
            System.out.println("Sending debit SMS to: " + toPhoneNumber);

            Message.creator(
                    new PhoneNumber(toPhoneNumber),
                    new PhoneNumber(fromNumber),
                    messageBody
            ).create();
        }

        @Async
        @Override
        public void sendCreditSMS(String toPhoneNumber, String amount, String txnId) {

            String messageBody =
                    "₹" + amount +
                            " credited to your account. Txn ID: " + txnId;
            System.out.println("Sending credit SMS to: " + toPhoneNumber);

            Message.creator(
                    new PhoneNumber(toPhoneNumber),
                    new PhoneNumber(fromNumber),
                    messageBody
            ).create();
        }


    }


