package com.billion_dollor_company.Bank_Server.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

public class TransactionIdGenerator {

    public static String generateTxnId() {

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

        String timestamp = LocalDateTime.now().format(formatter);

        int random = new Random().nextInt(9000) + 1000;

        return "UPI" + timestamp + random;
    }
}
