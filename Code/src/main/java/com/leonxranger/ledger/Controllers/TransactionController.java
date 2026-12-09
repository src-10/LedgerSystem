package com.leonxranger.ledger.Controllers;

import com.leonxranger.ledger.Exceptions.BadRequestException;
import com.leonxranger.ledger.Services.TransactionService;
import com.leonxranger.ledger.dto.Response_DTO.TransactionResponse;
import com.leonxranger.ledger.dto.TransactionRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {
    TransactionService transactionService;
    TransactionController(TransactionService transactionService){
        this.transactionService = transactionService;
    }


    private String IdempHealthCheck(List<String> keys){
        if (keys == null || keys.isEmpty())
            throw new BadRequestException("Idempotency-Key header is required");
        if (keys.size() > 1)
            throw new BadRequestException("Send exactly one Idempotency-Key header");
        String key = keys.get(0);
        if (key == null || key.isBlank())
            throw new BadRequestException("Idempotency-Key must not be blank");
        if (key.length() > 255)
            throw new BadRequestException("Idempotency-Key exceeds 255 characters");
        return key.trim();
    }


    @PostMapping
    public TransactionResponse createTransaction(@RequestBody TransactionRequest request,
                                                @RequestHeader( value = "Idempotency-Key" , required = false) List <String> idempotencyKeys){

        if(idempotencyKeys == null){
            throw new BadRequestException("No idempotency Key Passed!");
        }

        String idempotencyKey = IdempHealthCheck(idempotencyKeys);

        System.out.println("Sending Idempotency Key to Service layer: -> \n" + idempotencyKey);
        return transactionService.recordTransaction(request , idempotencyKey);

    }
}
