package com.growtask.config;

import javax.annotation.Priority;
import javax.inject.Inject;
import javax.interceptor.AroundInvoke;
import javax.interceptor.Interceptor;
import javax.interceptor.InvocationContext;
import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Interceptor CDI para gerenciamento de transações.
 * 
 * <p>
 * Este interceptor é ativado pela anotação {@link Transactional}
 * e gerencia automaticamente o início, commit e rollback de transações.
 * </p>
 * 
 * <h3>Comportamento:</h3>
 * <ul>
 * <li>Inicia uma transação antes da execução do método</li>
 * <li>Faz commit se o método completar com sucesso</li>
 * <li>Faz rollback se uma exceção for lançada</li>
 * <li>Suporta transações aninhadas (reutiliza transação existente)</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Transactional
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class TransactionInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(TransactionInterceptor.class);

    @Inject
    private EntityManager entityManager;

    /**
     * Intercepta chamadas de métodos anotados com @Transactional.
     * 
     * @param context Contexto da invocação
     * @return Resultado do método
     * @throws Exception Se ocorrer erro
     */
    @AroundInvoke
    public Object manageTransaction(InvocationContext context) throws Exception {
        EntityTransaction transaction = entityManager.getTransaction();
        boolean transactionOwner = false;

        try {
            // Só inicia transação se não houver uma ativa
            if (!transaction.isActive()) {
                logger.debug("Iniciando transação para: {}.{}",
                        context.getTarget().getClass().getSimpleName(),
                        context.getMethod().getName());
                transaction.begin();
                transactionOwner = true;
            }

            // Executa o método
            Object result = context.proceed();

            // Commit apenas se foi quem iniciou a transação
            if (transactionOwner && transaction.isActive()) {
                logger.debug("Commit da transação para: {}.{}",
                        context.getTarget().getClass().getSimpleName(),
                        context.getMethod().getName());
                transaction.commit();
            }

            return result;

        } catch (Exception e) {
            // Rollback apenas se foi quem iniciou a transação
            if (transactionOwner && transaction.isActive()) {
                logger.warn("Rollback da transação para: {}.{} - Erro: {}",
                        context.getTarget().getClass().getSimpleName(),
                        context.getMethod().getName(),
                        e.getMessage());
                transaction.rollback();
            }
            throw e;
        }
    }
}
