package com.billion_dollor_company.Bank_Server.service.impl;
import com.billion_dollor_company.Bank_Server.models.AccountInfo;
import com.billion_dollor_company.Bank_Server.service.interfaces.EmailService;
import com.billion_dollor_company.Bank_Server.service.interfaces.SMSService;

import com.billion_dollor_company.Bank_Server.exceptions.customExceptions.DataNotFoundException;
import com.billion_dollor_company.Bank_Server.exceptions.customExceptions.TransactionFailedException;
import com.billion_dollor_company.Bank_Server.exceptions.customExceptions.TransactionRequestException;
import com.billion_dollor_company.Bank_Server.payloads.AccountBasicDTO;
import com.billion_dollor_company.Bank_Server.models.projections.AccountBasicProjection;
import com.billion_dollor_company.Bank_Server.payloads.checkBalance.BalanceReqDTO;
import com.billion_dollor_company.Bank_Server.payloads.checkBalance.BalanceResDTO;
import com.billion_dollor_company.Bank_Server.payloads.fetchKeys.FetchKeysReqDTO;
import com.billion_dollor_company.Bank_Server.payloads.fetchKeys.FetchKeysResDTO;
import com.billion_dollor_company.Bank_Server.payloads.registration.RegistrationReqDTO;
import com.billion_dollor_company.Bank_Server.payloads.registration.RegistrationResDTO;
import com.billion_dollor_company.Bank_Server.payloads.transaction.TransactionReqDTO;
import com.billion_dollor_company.Bank_Server.payloads.transaction.TransactionResDTO;
import com.billion_dollor_company.Bank_Server.repository.AccountInfoRepository;
import com.billion_dollor_company.Bank_Server.service.interfaces.NpciApiService;
import com.billion_dollor_company.Bank_Server.service.interfaces.PSPService;
import com.billion_dollor_company.Bank_Server.util.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;


@Service
public class PSPServiceImpl implements PSPService {

    @Autowired
    private AccountInfoRepository accountInfoRepository;

    @Autowired
    private NpciApiService npciApiService;

    @Autowired
    private SMSService smsService;

    @Autowired
    private EmailService emailService;

    @PersistenceContext
    private EntityManager entityManager;

    public PSPServiceImpl(AccountInfoRepository accountInfoRepository, NpciApiService npciApiService, SMSService smsService, EmailService emailService) {
        this.accountInfoRepository = accountInfoRepository;
        this.npciApiService = npciApiService;
        this.smsService=smsService;
        this.emailService=emailService;
    }

    @Override
    public AccountBasicDTO getAccountInfo(AccountBasicDTO infoRequest) {
        String upiID = infoRequest.getUpiID();
        AccountBasicProjection projection = accountInfoRepository.getBasicInfoByUpiID(upiID);
        if (projection == null) {
            throw new DataNotFoundException("The information for the account corresponding to upiID: " + infoRequest.getUpiID() + " was not found.");
        }
        return new AccountBasicDTO(projection);
    }

    @Override
    public BalanceResDTO getAccountBalance(BalanceReqDTO infoRequest) {
        return npciApiService.getAccountBalance(infoRequest);
    }

    @Override
    public RegistrationResDTO register(RegistrationReqDTO infoRequest) {
        return npciApiService.register(infoRequest);
    }

    @Override
    public FetchKeysResDTO fetchKeys() {
        return npciApiService.fetchKeys();
    }

    @Override
    public TransactionResDTO initiateTransaction(TransactionReqDTO requestInfo) {

        if (requestInfo.getPayeeUpiID().equals(requestInfo.getPayerUpiID())) {
            throw new DataNotFoundException("Payer is same as Payee");
        }

        // Fetch users from DB
        AccountInfo payerAccount =
                accountInfoRepository.findByUpiID(requestInfo.getPayerUpiID());

        AccountInfo payeeAccount =
                accountInfoRepository.findByUpiID(requestInfo.getPayeeUpiID());

        if (payerAccount == null || payeeAccount == null) {
            throw new DataNotFoundException("Account not found");
        }

        // Call NPCI
        TransactionResDTO npcResponse =
                npciApiService.initiateTransaction(requestInfo);

        // Trigger Notifications ONLY if SUCCESS
        if (Constants.Status.SUCCESS
                .equalsIgnoreCase(npcResponse.getStatus())) {

            // Fetch updated balances

            entityManager.clear();
            payerAccount = accountInfoRepository
                    .findByUpiID(requestInfo.getPayerUpiID());

            payeeAccount = accountInfoRepository
                    .findByUpiID(requestInfo.getPayeeUpiID());
            // SMS Notification
            try {

                smsService.sendDebitSMS(
                        payerAccount.getMobileNo(),
                        requestInfo.getAmountToTransfer().toString(),
                        npcResponse.getTransactionId()
                );

                smsService.sendCreditSMS(
                        payeeAccount.getMobileNo(),
                        requestInfo.getAmountToTransfer().toString(),
                        npcResponse.getTransactionId()
                );

            } catch (Exception e) {
                System.out.println("SMS failed: " + e.getMessage());
            }

            // Email Notification
            try {

                emailService.sendDebitEmail(
                        payerAccount.getEmail(),
                        payerAccount.getFirstName(),
                        requestInfo.getAmountToTransfer(),
                        payerAccount.getBalance()
                );

                emailService.sendCreditEmail(
                        payeeAccount.getEmail(),
                        payeeAccount.getFirstName(),
                        requestInfo.getAmountToTransfer(),
                        payeeAccount.getBalance()
                );

            } catch (Exception e) {
                System.out.println("Email failed: " + e.getMessage());
            }
        }



        return npcResponse;
    }





}
