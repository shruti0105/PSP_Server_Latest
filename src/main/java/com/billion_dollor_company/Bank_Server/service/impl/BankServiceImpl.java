package com.billion_dollor_company.Bank_Server.service.impl;


import com.billion_dollor_company.Bank_Server.exceptions.customExceptions.CheckBalanceFailedException;
import com.billion_dollor_company.Bank_Server.exceptions.customExceptions.TransactionFailedException;
import com.billion_dollor_company.Bank_Server.models.AccountInfo;
import com.billion_dollor_company.Bank_Server.models.AccountPasswordInfo;
import com.billion_dollor_company.Bank_Server.models.projections.BalanceInfoProjection;
import com.billion_dollor_company.Bank_Server.payloads.checkBalance.BalanceReqDTO;
import com.billion_dollor_company.Bank_Server.payloads.checkBalance.BalanceResDTO;
import com.billion_dollor_company.Bank_Server.payloads.transaction.TransactionReqDTO;
import com.billion_dollor_company.Bank_Server.payloads.transaction.TransactionResDTO;
import com.billion_dollor_company.Bank_Server.repository.AccountInfoRepository;
import com.billion_dollor_company.Bank_Server.repository.AccountPasswordRepository;
import com.billion_dollor_company.Bank_Server.service.interfaces.BankService;
import com.billion_dollor_company.Bank_Server.service.interfaces.DatabasePWHashService;
import com.billion_dollor_company.Bank_Server.util.Constants;
import com.billion_dollor_company.Bank_Server.util.TransactionIdGenerator;
import com.billion_dollor_company.Bank_Server.util.cryptography.DecryptionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.billion_dollor_company.Bank_Server.service.interfaces.SMSService;
import java.util.UUID;

@Service
public class BankServiceImpl implements BankService {

    private final AccountInfoRepository accountInfoRepository;

    private final AccountPasswordRepository accountPasswordRepository;

    private final DatabasePWHashService databasePWHashService;

    private final SMSService smsService;

    @Autowired
    public BankServiceImpl(AccountInfoRepository accountInfoRepository, AccountPasswordRepository accountPasswordRepository, DatabasePWHashService databasePWHashService, SMSService smsService) {
        this.accountInfoRepository = accountInfoRepository;
        this.accountPasswordRepository = accountPasswordRepository;
        this.databasePWHashService = databasePWHashService;
        this.smsService = smsService;
    }

    private String getDecryptedPassword(String encryptedPWEntered) {
        // We decrypt the password.
        DecryptionManager decryptionManager = new DecryptionManager(Constants.Keys.BANK_PRIVATE_KEY, "Bank's private key");
        return decryptionManager.getDecryptedMessage(encryptedPWEntered);
    }

    private boolean isPasswordCorrect(String upiID, String encryptedPassword) {

        // This is the actual password which was entered. (Example: 123456)
        String pwEntered = getDecryptedPassword(encryptedPassword);
        System.out.println("Decrypted password at the bank is : " + pwEntered);

        // The pwEntered is a regular string but the correct passwords are stored in the DB by hashing them with SHA 256. We need to hash the entered password.
        String hashedPwEntered = databasePWHashService.getHashedPassword(pwEntered);

        // This is the correct password. payerAccountInfo was fetched from DB.
        AccountPasswordInfo payeeAccountPasswordInfo = accountPasswordRepository.findByUpiID(upiID);
        String hashedPwCorrect = payeeAccountPasswordInfo.getHashedPassword();

        // check if the entered password which was hashed matches the correct password hash.
        // same pin will have the same hashes. if the hashes are same, the pw is correct.
        return hashedPwEntered.equals(hashedPwCorrect);
    }


    @Override
    public BalanceResDTO getAccountBalance(BalanceReqDTO requestInfo) {
        String upiID = requestInfo.getUpiID();
        String encryptedPassword = requestInfo.getEncryptedPassword();

        // create a response variable. set the status to failed, will get updated to success if everything goes correctly.
        BalanceResDTO responseInfo = new BalanceResDTO();
        responseInfo.setStatus(Constants.Status.FAILED);

        //check if the upiID exists.
        if (!accountInfoRepository.existsByUpiID(upiID)) {
            responseInfo.setMessage(Constants.Messages.NO_ACCOUNT_FOUND + upiID);
        } else if (!isPasswordCorrect(upiID, encryptedPassword)) { // check if password entered is incorrect.
            responseInfo.setMessage(Constants.Messages.INCORRECT_PASSWORD);
        } else {

            // the password was correct. can fetch from repository now.
            BalanceInfoProjection projection = accountInfoRepository.getAccountBalanceByUpiID(upiID);
            responseInfo = new BalanceResDTO(projection);

            // update from failed to success.
            responseInfo.setStatus(Constants.Status.SUCCESS);
        }

        // if anything was failed, throw error.
        if (responseInfo.getStatus().equals(Constants.Status.FAILED)) {
            throw new CheckBalanceFailedException(upiID, responseInfo.getMessage());
        }

        return responseInfo;
    }


    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = Exception.class)
    @Override
    public TransactionResDTO initiateTransaction(TransactionReqDTO requestInfo) {

        String requestId = requestInfo.getRequestId();



        String payerUpiID = requestInfo.getPayerUpiID();
        String payeeUpiID = requestInfo.getPayeeUpiID();

        String txnId = TransactionIdGenerator.generateTxnId();

        System.out.println("Transaction Started. TxnID: " + txnId +
                " RequestID: " + requestId);

        AccountInfo payerAccountInfo = accountInfoRepository.findByUpiID(payerUpiID);
        AccountInfo payeeAccountInfo = accountInfoRepository.findByUpiID(payeeUpiID);

        TransactionResDTO responseInfo = new TransactionResDTO();

        responseInfo.setTransactionId(txnId);
        responseInfo.setStatus(Constants.Status.FAILED);

        if (payerAccountInfo == null) {
            responseInfo.setMessage(Constants.Messages.NO_PAYER_ACCOUNT_FOUND);

        } else if (payeeAccountInfo == null) {
            responseInfo.setMessage(Constants.Messages.NO_PAYEE_ACCOUNT_FOUND);

        } else {

            if (isPasswordCorrect(payerUpiID, requestInfo.getEncryptedPassword())) {

                float amountToPay = Float.parseFloat(requestInfo.getAmountToTransfer());
                float payerAccountBalance = Float.parseFloat(payerAccountInfo.getBalance());
                float payeeAccountBalance = Float.parseFloat(payeeAccountInfo.getBalance());

                if (amountToPay <= payerAccountBalance) {

                    float newPayerBalance = payerAccountBalance - amountToPay;
                    float newPayeeBalance = payeeAccountBalance + amountToPay;

                    try {

                        accountInfoRepository.updateBalance(
                                String.valueOf(newPayerBalance), payerUpiID);

                        accountInfoRepository.updateBalance(
                                String.valueOf(newPayeeBalance), payeeUpiID);

                        responseInfo.setStatus(Constants.Status.SUCCESS);
                        responseInfo.setMessage(Constants.Messages.SUCCESSFUL_PAYMENT);

                    } catch (Exception e) {

                        responseInfo.setMessage(
                                Constants.Messages.SOME_ERROR_OCCURRED +
                                        ". Transaction failed: " + e.getMessage());
                    }

                } else {
                    responseInfo.setMessage(Constants.Messages.NOT_ENOUGH_BALANCE);
                }

            } else {
                responseInfo.setMessage(Constants.Messages.INCORRECT_PASSWORD);
            }
        }

        if (responseInfo.getStatus().equals(Constants.Status.FAILED)) {
            throw new TransactionFailedException(responseInfo.getMessage());
        }

        return responseInfo;
    }


}
