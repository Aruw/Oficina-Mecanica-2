package com.aruw.oficina.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepeticaoEmConflitoTest {

    private final AtomicInteger chamadas = new AtomicInteger();

    private Supplier<String> falhando(int vezes, RuntimeException erro) {
        Supplier<String> alvo = () -> {
            if (chamadas.incrementAndGet() <= vezes) {
                throw erro;
            }
            return "ok";
        };
        ProxyFactory fabrica = new ProxyFactory(Supplier.class, new RepeticaoEmConflito(0));
        fabrica.setTarget(alvo);
        @SuppressWarnings("unchecked")
        Supplier<String> proxy = (Supplier<String>) fabrica.getProxy();
        return proxy;
    }

    private static DataIntegrityViolationException violacao(String sqlState) {
        return new DataIntegrityViolationException("violação", new SQLException("erro", sqlState));
    }

    @Test
    void repeteQuandoHaConflitoOuCadastroDuplicado() {
        assertThat(falhando(2, new OptimisticLockingFailureException("versão")).get()).isEqualTo("ok");
        assertThat(chamadas).hasValue(3);
        chamadas.set(0);
        assertThat(falhando(1, violacao("23505")).get()).isEqualTo("ok");
        assertThat(chamadas).hasValue(2);
    }

    @Test
    void desisteDepoisDoLimiteDeTentativas() {
        Supplier<String> alvo = falhando(Integer.MAX_VALUE, violacao("23505"));
        assertThatThrownBy(alvo::get).isInstanceOf(ConcurrencyFailureException.class);
        assertThat(chamadas).hasValue(RepeticaoEmConflito.MAXIMO_TENTATIVAS);
    }

    @Test
    void naoRepeteOutrosErros() {
        for (RuntimeException erro : new RuntimeException[]{violacao("22003"), new IllegalStateException("x"),
                new DataIntegrityViolationException("sem causa SQL")}) {
            chamadas.set(0);
            Supplier<String> alvo = falhando(1, erro);
            assertThatThrownBy(alvo::get).isSameAs(erro);
            assertThat(chamadas).hasValue(1);
        }
    }

    @Test
    void naoRepeteDentroDeUmaTransacaoJaAberta() {
        Supplier<String> alvo = falhando(1, new OptimisticLockingFailureException("versão"));
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatThrownBy(alvo::get).isInstanceOf(OptimisticLockingFailureException.class);
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
        assertThat(chamadas).hasValue(1);
    }
}
