package com.leonxranger.ledger.Repository;

import com.leonxranger.ledger.entity.Idempotency;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface IdempotencyRepository extends JpaRepository<Idempotency ,String> {
    @Modifying
    @Query(value = "INSERT INTO idempotency_keys (idempotency_key,request_hash,created_at)"+
                    "VALUES( :Key ,:Hash,now()) ON CONFLICT (idempotency_key) DO NOTHING" ,nativeQuery = true)
    int claim(@Param("Key") String key , @Param("Hash") String Hash);

    @Modifying
    @Query(value = "UPDATE idempotency_keys SET transaction_id = :transaction_id WHERE idempotency_key = :Key" ,nativeQuery = true)
    int attach(@Param("Key") String Key, @Param("transaction_id") Long Txid);

    //returns the exact no. of rows affected by the query
}

