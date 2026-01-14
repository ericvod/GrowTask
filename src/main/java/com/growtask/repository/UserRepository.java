package com.growtask.repository;

import java.util.List;
import java.util.Optional;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.TypedQuery;

import com.growtask.config.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.User;

/**
 * Repositório JPA para a entidade User.
 * 
 * <p>
 * Esta classe implementa todas as operações de acesso a dados
 * para usuários, utilizando JPA/Hibernate.
 * </p>
 * 
 * <h3>Operações Disponíveis:</h3>
 * <ul>
 * <li>CRUD básico (save, findById, update, delete)</li>
 * <li>Busca por Google ID</li>
 * <li>Busca por email</li>
 * <li>Listagem de usuários ativos</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@ApplicationScoped
public class UserRepository {

    private static final Logger logger = LoggerFactory.getLogger(UserRepository.class);

    @Inject
    private EntityManager entityManager;

    // =========================================================================
    // Operações CRUD
    // =========================================================================

    /**
     * Salva um novo usuário no banco de dados.
     * 
     * @param user Usuário a salvar
     * @return Usuário salvo com ID gerado
     */
    @Transactional
    public User save(User user) {
        logger.debug("Salvando novo usuário: {}", user.getEmail());

        entityManager.persist(user);
        entityManager.flush();

        logger.info("Usuário salvo com ID: {}", user.getId());
        return user;
    }

    /**
     * Busca um usuário pelo ID interno.
     * 
     * @param id ID do usuário
     * @return Optional contendo o usuário se encontrado
     */
    public Optional<User> findById(Long id) {
        logger.debug("Buscando usuário por ID: {}", id);

        User user = entityManager.find(User.class, id);
        return Optional.ofNullable(user);
    }

    /**
     * Atualiza um usuário existente.
     * 
     * @param user Usuário com dados atualizados
     * @return Usuário atualizado
     */
    @Transactional
    public User update(User user) {
        logger.debug("Atualizando usuário: id={}", user.getId());

        User updated = entityManager.merge(user);
        entityManager.flush();

        logger.debug("Usuário atualizado com sucesso");
        return updated;
    }

    /**
     * Remove um usuário do banco de dados.
     * 
     * @param id ID do usuário a remover
     * @return true se removido com sucesso
     */
    @Transactional
    public boolean delete(Long id) {
        logger.debug("Removendo usuário: id={}", id);

        User user = entityManager.find(User.class, id);
        if (user != null) {
            entityManager.remove(user);
            logger.info("Usuário removido: id={}", id);
            return true;
        }

        logger.warn("Usuário não encontrado para remoção: id={}", id);
        return false;
    }

    // =========================================================================
    // Consultas Específicas
    // =========================================================================

    /**
     * Busca um usuário pelo Google ID.
     * 
     * <p>
     * Este é o método principal usado após autenticação OAuth
     * para verificar se o usuário já existe no sistema.
     * </p>
     * 
     * @param googleId ID do Google
     * @return Optional contendo o usuário se encontrado
     */
    public Optional<User> findByGoogleId(String googleId) {
        logger.debug("Buscando usuário por Google ID: {}", googleId);

        try {
            TypedQuery<User> query = entityManager.createQuery(
                    "SELECT u FROM User u WHERE u.googleId = :googleId", User.class);
            query.setParameter("googleId", googleId);

            User user = query.getSingleResult();
            return Optional.of(user);

        } catch (NoResultException e) {
            logger.debug("Usuário não encontrado com Google ID: {}", googleId);
            return Optional.empty();
        }
    }

    /**
     * Busca um usuário pelo email.
     * 
     * @param email Email do usuário
     * @return Optional contendo o usuário se encontrado
     */
    public Optional<User> findByEmail(String email) {
        logger.debug("Buscando usuário por email: {}", email);

        try {
            TypedQuery<User> query = entityManager.createQuery(
                    "SELECT u FROM User u WHERE u.email = :email", User.class);
            query.setParameter("email", email);

            User user = query.getSingleResult();
            return Optional.of(user);

        } catch (NoResultException e) {
            logger.debug("Usuário não encontrado com email: {}", email);
            return Optional.empty();
        }
    }

    /**
     * Lista todos os usuários.
     * 
     * @return Lista de todos os usuários
     */
    public List<User> findAll() {
        logger.debug("Listando todos os usuários");

        TypedQuery<User> query = entityManager.createQuery(
                "SELECT u FROM User u ORDER BY u.name", User.class);

        return query.getResultList();
    }

    /**
     * Lista apenas usuários ativos.
     * 
     * @return Lista de usuários ativos
     */
    public List<User> findAllActive() {
        logger.debug("Listando usuários ativos");

        TypedQuery<User> query = entityManager.createQuery(
                "SELECT u FROM User u WHERE u.active = true ORDER BY u.name", User.class);

        return query.getResultList();
    }

    /**
     * Conta o total de usuários.
     * 
     * @return Número total de usuários
     */
    public long count() {
        TypedQuery<Long> query = entityManager.createQuery(
                "SELECT COUNT(u) FROM User u", Long.class);

        return query.getSingleResult();
    }

    /**
     * Verifica se existe um usuário com o email especificado.
     * 
     * @param email Email a verificar
     * @return true se existir
     */
    public boolean existsByEmail(String email) {
        TypedQuery<Long> query = entityManager.createQuery(
                "SELECT COUNT(u) FROM User u WHERE u.email = :email", Long.class);
        query.setParameter("email", email);

        return query.getSingleResult() > 0;
    }

    /**
     * Verifica se existe um usuário com o Google ID especificado.
     * 
     * @param googleId Google ID a verificar
     * @return true se existir
     */
    public boolean existsByGoogleId(String googleId) {
        TypedQuery<Long> query = entityManager.createQuery(
                "SELECT COUNT(u) FROM User u WHERE u.googleId = :googleId", Long.class);
        query.setParameter("googleId", googleId);

        return query.getSingleResult() > 0;
    }
}
