package com.leonxranger.ledger.Exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
public class IdempotencyKeyReuse extends RuntimeException{
    public IdempotencyKeyReuse(String Key){
        super("Idempotency-Key '" + Key + "' was already used with a different request");
    }
}
