package com.aruw.oficina.infrastructure.config;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.ProxyMethodInvocation;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.SQLException;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Repete o caso de uso, em uma transação nova, quando outra requisição alterou ou cadastrou os mesmos dados ao mesmo
 * tempo. Na nova tentativa o caso de uso já enxerga o que a outra gravou.
 */
class RepeticaoEmConflito implements MethodInterceptor {

    static final int MAXIMO_TENTATIVAS = 5;
    private static final String CHAVE_DUPLICADA = "23505";
    private static final Logger log = LoggerFactory.getLogger(RepeticaoEmConflito.class);

    private final long esperaMaximaMs;

    RepeticaoEmConflito(long esperaMaximaMs) {
        this.esperaMaximaMs = esperaMaximaMs;
    }

    @Override
    public Object invoke(MethodInvocation chamada) throws Throwable {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            return chamada.proceed();
        }
        for (int tentativa = 1; ; tentativa++) {
            try {
                return ((ProxyMethodInvocation) chamada).invocableClone().proceed();
            } catch (DataAccessException e) {
                if (!isConflito(e)) {
                    throw e;
                }
                if (tentativa == MAXIMO_TENTATIVAS) {
                    throw new ConcurrencyFailureException("Conflito persistiu após " + tentativa + " tentativas", e);
                }
                log.debug("Conflito em {} (tentativa {}): repetindo", chamada.getMethod().getName(), tentativa);
                Thread.sleep(ThreadLocalRandom.current().nextLong(esperaMaximaMs * tentativa + 1));
            }
        }
    }

    private static boolean isConflito(DataAccessException e) {
        return e instanceof ConcurrencyFailureException
                || e instanceof DataIntegrityViolationException
                && NestedExceptionUtils.getMostSpecificCause(e) instanceof SQLException causa
                && CHAVE_DUPLICADA.equals(causa.getSQLState());
    }
}
