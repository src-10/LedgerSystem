package com.leonxranger.ledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "idempotency_keys")
@Getter @Setter @NoArgsConstructor
public class Idempotency {

    @Id
    @Column(name = "idempotency_key")
    private String idempotency_key;

    @Column(name = "request_hash",nullable = false)
    private String Request_hash;

    @Column(name = "transaction_id",nullable = false)
    private Long transaction_id;

    @Column(name = "created_at" , nullable = false)
    private LocalDateTime created_at;
}
