package com.leonxranger.ledger.Services;

import com.leonxranger.ledger.Repository.TransactionItemRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Set;
import java.util.logging.Logger;

@Slf4j
@Service
public class ReconciliationService {
    private static final Logger logger = Logger.getLogger(ReconciliationService.class.getName());
    private final BalancedServiceCache balancedServiceCache;
    private final ReportingService reportingService;
    private final TransactionItemRepository transactionItemRepository;
    ReconciliationService(BalancedServiceCache balancedServiceCache ,ReportingService reportingService,
                            TransactionItemRepository transactionItemRepository){
        this.balancedServiceCache = balancedServiceCache;
        this.reportingService = reportingService;
        this.transactionItemRepository = transactionItemRepository;
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void reconcileBalances(){
        logger.info("Starting nightly Ledger reconciliation...");


        Set<String> activeKeys = balancedServiceCache.GetAllKeys();
        if(activeKeys.isEmpty()){
            logger.severe("Empty Cache! Please perform a transaction first");
            return;
        }


        for(String rediscode : activeKeys){

            if (!rediscode.contains(":")) {
                logger.warning("Found malformed Redis key, skipping: " + rediscode);
                continue;
            }


            String accountCode = rediscode.split(":")[1];

            BigDecimal accountBalance = transactionItemRepository.GetSingleAccountBalance(accountCode);
            if(accountBalance == null){
                accountBalance = BigDecimal.ZERO;
            }

            BigDecimal cachedBalance = balancedServiceCache.getBalance(accountCode);

            if(cachedBalance != null && accountBalance.compareTo(cachedBalance) != 0){
                logger.severe(String.format("CACHE DRIFT DETECTED for account %s. DB: %s, Cache: %s",
                        accountCode, accountBalance, cachedBalance));


                //“The database is the source of truth, so I treat the cache as disposable. When something changes,
                // I delete the cached entry instead of writing a new value into it. If I wrote a computed value,
                // I’d risk caching a number that’s already out of date, because another transaction can commit between computing it and writing it.
                // If I delete, the next read recomputes from the DB, so the cache can only ever hold something that was read from the DB at read time.
                // It’s also simpler and idempotent: deleting twice is harmless
                // , while updating twice in the wrong order leaves a wrong value
                balancedServiceCache.clearCache(accountCode );

            }

        }

        logger.info("Nightly ledger reconciliation complete.");
    }


}
