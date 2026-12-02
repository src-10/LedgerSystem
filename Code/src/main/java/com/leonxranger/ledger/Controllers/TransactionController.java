package com.leonxranger.ledger.Controllers;

import com.leonxranger.ledger.Services.TransactionService;
import com.leonxranger.ledger.dto.Response_DTO.TransactionResponse;
import com.leonxranger.ledger.dto.TransactionRequest;
import com.leonxranger.ledger.entity.Accounts;
import com.leonxranger.ledger.entity.TransactionItem;
import com.leonxranger.ledger.entity.Transactions;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {
    TransactionService transactionService;
    TransactionController(TransactionService transactionService){
        this.transactionService = transactionService;
    }


    private String IdempHealthCheck(List<String> idempotencyKeys){

        //check for only one idemp key
        if(idempotencyKeys!= null || idempotencyKeys.size() != 1){
            throw new IllegalArgumentException("More than 1 idempotency Key passed!");
        }

        String key = idempotencyKeys.get(0);

        //check for a maximum length of characters
        if(key.length() > 255){
            throw new IllegalArgumentException("Idempotency Key exceeded the maximum allowed length!");
        }

        return key;
    }


    @PostMapping
    public TransactionResponse createTransaction(@RequestBody TransactionRequest request,
                                                @RequestHeader( value = "Idempotency-Key" , required = false) List <String> idempotencyKeys){

        if(idempotencyKeys == null){
            throw new IllegalArgumentException("No idempotency Key Passed!");
        }

        List<TransactionItem> entityItems = new ArrayList<>();
            for(var dtoItem : request.getItemlist()){
                Accounts hollowAccount  = new Accounts();
                hollowAccount.setCode(dtoItem.getAccountCode());

                TransactionItem item = new TransactionItem();
                item.setAccount(hollowAccount);
                item.setAmount(dtoItem.getAmount());

                entityItems.add(item);

            }

            String idempotencyKey = IdempHealthCheck(idempotencyKeys);

            System.out.println("Sending Idempotency Key to Service layer: -> \n" + idempotencyKey);
            Transactions savedTransaction =  transactionService.recordTransaction(request , idempotencyKey);
            return  transactionService.mapTodO(savedTransaction);

    }
}
