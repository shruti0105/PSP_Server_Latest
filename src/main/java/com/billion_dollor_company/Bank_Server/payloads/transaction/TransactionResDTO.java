package com.billion_dollor_company.Bank_Server.payloads.transaction;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JacksonXmlRootElement(localName = "response")
@Builder
public class TransactionResDTO {
    public String status;
    public String message;
    private String transactionId;

//    public String getTransactionId() {
//        return "1234";
//    }
//
//    public String getStatus() {
//        return "SUCCESS";
//
//    }
}
