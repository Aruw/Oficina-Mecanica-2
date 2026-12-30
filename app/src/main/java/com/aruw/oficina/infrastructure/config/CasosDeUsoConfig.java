package com.aruw.oficina.infrastructure.config;

import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.ComponenteDeAplicacao;
import com.aruw.oficina.application.shared.SomenteLeitura;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.AopUtils;
import org.springframework.aop.support.DefaultPointcutAdvisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Role;
import org.springframework.core.Ordered;
import org.springframework.transaction.interceptor.RuleBasedTransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.lang.reflect.Method;

@Configuration(proxyBeanMethods = false)
@ComponentScan(
        basePackages = "com.aruw.oficina.application",
        useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter(type = FilterType.ANNOTATION,
                classes = {CasoDeUso.class, ComponenteDeAplicacao.class}))
public class CasosDeUsoConfig {

    private static final long ESPERA_MAXIMA_MS = 50;
    private static final int ORDEM_TRANSACAO = Ordered.LOWEST_PRECEDENCE;

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor repeticaoDosCasosDeUso() {
        DefaultPointcutAdvisor advisor = new DefaultPointcutAdvisor(
                new AnnotationMatchingPointcut(CasoDeUso.class, true), new RepeticaoEmConflito(ESPERA_MAXIMA_MS));
        advisor.setOrder(ORDEM_TRANSACAO - 1); // por fora da transação: cada tentativa abre uma nova
        return advisor;
    }

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor transacaoDosCasosDeUso(BeanFactory beanFactory) {
        TransactionInterceptor interceptor = new TransactionInterceptor();
        interceptor.setTransactionAttributeSource(atributosTransacionais());
        interceptor.setBeanFactory(beanFactory);
        DefaultPointcutAdvisor advisor = new DefaultPointcutAdvisor(
                new AnnotationMatchingPointcut(CasoDeUso.class, true), interceptor);
        advisor.setOrder(ORDEM_TRANSACAO);
        return advisor;
    }

    static TransactionAttributeSource atributosTransacionais() {
        return (Method metodo, Class<?> classe) -> {
            if (classe == null || !classe.isAnnotationPresent(CasoDeUso.class)) {
                return null;
            }
            Method implementacao = AopUtils.getMostSpecificMethod(metodo, classe);
            RuleBasedTransactionAttribute atributo = new RuleBasedTransactionAttribute();
            atributo.setReadOnly(implementacao.isAnnotationPresent(SomenteLeitura.class));
            return atributo;
        };
    }
}
