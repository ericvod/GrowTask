package com.growtask.config;

import javax.enterprise.context.ApplicationScoped;
import javax.enterprise.context.RequestScoped;
import javax.enterprise.inject.Disposes;
import javax.enterprise.inject.Produces;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Producer CDI para EntityManager.
 * 
 * <p>
 * Esta classe é responsável por criar e gerenciar instâncias
 * de EntityManager para injeção de dependências via CDI.
 * </p>
 * 
 * <p>
 * O EntityManagerFactory é criado uma única vez (ApplicationScoped)
 * e reutilizado para criar EntityManagers (RequestScoped).
 * </p>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@ApplicationScoped
public class EntityManagerProducer {

    private static final Logger logger = LoggerFactory.getLogger(EntityManagerProducer.class);

    private static final String PERSISTENCE_UNIT_NAME = "growtaskPU";

    private EntityManagerFactory emf;

    /**
     * Obtém ou cria o EntityManagerFactory.
     * 
     * @return EntityManagerFactory singleton
     */
    private synchronized EntityManagerFactory getEntityManagerFactory() {
        if (emf == null || !emf.isOpen()) {
            logger.info("Criando EntityManagerFactory para persistence unit: {}", PERSISTENCE_UNIT_NAME);
            emf = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT_NAME);
            logger.info("EntityManagerFactory criado com sucesso");
        }
        return emf;
    }

    /**
     * Produz um EntityManager para injeção CDI.
     * 
     * <p>
     * O EntityManager é criado com escopo de Request, ou seja,
     * uma nova instância é criada para cada requisição HTTP.
     * </p>
     * 
     * @return EntityManager para a requisição atual
     */
    @Produces
    @RequestScoped
    public EntityManager createEntityManager() {
        logger.debug("Criando novo EntityManager");
        EntityManager em = getEntityManagerFactory().createEntityManager();
        return em;
    }

    /**
     * Fecha o EntityManager quando o escopo da requisição termina.
     * 
     * @param em EntityManager a ser fechado
     */
    public void closeEntityManager(@Disposes EntityManager em) {
        if (em != null && em.isOpen()) {
            logger.debug("Fechando EntityManager");
            em.close();
        }
    }

    /**
     * Fecha o EntityManagerFactory quando a aplicação é desligada.
     * Chamado pelo container CDI no shutdown.
     */
    public void shutdown() {
        if (emf != null && emf.isOpen()) {
            logger.info("Fechando EntityManagerFactory");
            emf.close();
        }
    }
}
