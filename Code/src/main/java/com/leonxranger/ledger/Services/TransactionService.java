package com.leonxranger.ledger.Services;

import com.leonxranger.ledger.Exceptions.AccountNotFoundException;
import com.leonxranger.ledger.Exceptions.BadRequestException;
import com.leonxranger.ledger.Exceptions.IdempotencyKeyReuse;
import com.leonxranger.ledger.Repository.AccountRepository;
import com.leonxranger.ledger.Repository.IdempotencyRepository;
import com.leonxranger.ledger.Repository.TransactionRepository;
import com.leonxranger.ledger.dto.Response_DTO.TransactionItemResponse;
import com.leonxranger.ledger.dto.Response_DTO.TransactionResponse;
import com.leonxranger.ledger.dto.TransactionRequest;
import com.leonxranger.ledger.entity.Accounts;
import com.leonxranger.ledger.entity.Idempotency;
import com.leonxranger.ledger.entity.TransactionItem;
import com.leonxranger.ledger.entity.Transactions;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


//todo: error check for

@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BalancedServiceCache balancedServiceCache;
    private final IdempotencyRepository idempotencyRepository;

    //constructor
      public TransactionService(AccountRepository accountRepository ,
                                TransactionRepository transactionRepository
                                ,BalancedServiceCache balancedServiceCache,
                                IdempotencyRepository idempotencyRepository){
          this.accountRepository = accountRepository;
          this.transactionRepository = transactionRepository;
          this.balancedServiceCache = balancedServiceCache;
          this.idempotencyRepository = idempotencyRepository;
      }

    private void ValidateTransaction(List<TransactionItem> items){
        if (items == null || items.size() < 2) {
            throw new BadRequestException("Transaction must have at least 2 items");
        }

        BigDecimal total = BigDecimal.ZERO;

        for(TransactionItem transactionItem: items){
            BigDecimal amount = transactionItem.getAmount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) == 0) {
                throw new BadRequestException("Transaction item amount must be non-null and non-zero");
            }
            total = total.add(amount);
        }

        if (total.compareTo(BigDecimal.ZERO) != 0){
            throw new BadRequestException("Transaction is unbalanced! Off by:" + total);
        }
    }

    @Transactional
    public TransactionResponse recordTransaction(TransactionRequest request ,
                                                 String IdempotencyKey){
        String HashedRequest = SHA_Utility.generateHash(request);
        if(idempotencyRepository.claim(IdempotencyKey , HashedRequest) == 0){

            Idempotency prev_record = idempotencyRepository.findById(IdempotencyKey).orElseThrow();

            if(prev_record.getRequest_hash().equals(HashedRequest)){
                Transactions existing = transactionRepository.findById(prev_record.getTransaction_id()).orElseThrow();
                return mapTodO(existing);
            }else{
                throw new IdempotencyKeyReuse(IdempotencyKey);
            }
        }

        if (request.getItemlist() == null || request.getItemlist().size() < 2) {
            throw new BadRequestException("Transaction must have at least 2 items");
        }

        List<TransactionItem> items = new ArrayList<>();
        for(var dtoItem : request.getItemlist()){
            Accounts hollowAccount  = new Accounts();
            hollowAccount.setCode(dtoItem.getAccountCode());

            TransactionItem item = new TransactionItem();
            item.setAccount(hollowAccount);
            item.setAmount(dtoItem.getAmount());

            items.add(item);

        }
        ValidateTransaction(items);

        List<String> sortedCodes = items.stream()
                .map(item -> item.getAccount().getCode())
                .distinct()
                .sorted()
                .toList();

        Map<String, Accounts> lockedAccounts = new HashMap<>();
        for (String code : sortedCodes) {
            Accounts lockedAccount = accountRepository.findByCodeForUpdate(code)
                    .orElseThrow(() -> new AccountNotFoundException("Account not Found: " + code));
            lockedAccounts.put(code, lockedAccount);
        }

        for(TransactionItem item : items) {
            item.setAccount(lockedAccounts.get(item.getAccount().getCode()));
        }

        Transactions newtransaction = new Transactions();
        newtransaction.setDate(java.time.LocalDateTime.now());
        newtransaction.setDescription(request.getDescription());

        for(TransactionItem item : items){
            item.setTransaction(newtransaction);
        }

        newtransaction.setItems(items);

        Transactions savedTransaction = transactionRepository.save(newtransaction);
        idempotencyRepository.attach(IdempotencyKey , savedTransaction.getId());

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String code : sortedCodes) {
                    try {
                        balancedServiceCache.clearCache(code);
                    } catch (Exception e) {
                        log.warn("Failed to clear balance cache for account {}: {}", code, e.getMessage());
                    }
                }
            }
        });

        return mapTodO(savedTransaction);
    }

    public TransactionResponse mapTodO(Transactions transaction){
          TransactionResponse response = new TransactionResponse();
          response.setDate(transaction.getDate());
          response.setDescription(transaction.getDescription());
          response.setId(transaction.getId());

          List<TransactionItemResponse> itemResponses = transaction.getItems().stream().map(item ->{
              TransactionItemResponse  itemresp = new TransactionItemResponse();
              itemresp.setId(item.getId());
              itemresp.setAccountCode(item.getAccount().getCode());
              itemresp.setAmount(item.getAmount());

              return  itemresp;
          }).toList();

          response.setItems(itemResponses);
          return response;

    }


}
