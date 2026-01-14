package com.growtask.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;
import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;

import com.growtask.config.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.Task;
import com.growtask.model.Task.Priority;
import com.growtask.model.Task.Status;

/**
 * Repositório JPA para a entidade Task.
 * 
 * <p>
 * Esta classe implementa todas as operações de acesso a dados
 * para tarefas, utilizando JPA/Hibernate.
 * </p>
 * 
 * <h3>Operações Disponíveis:</h3>
 * <ul>
 * <li>CRUD básico (save, findById, update, delete)</li>
 * <li>Busca por usuário</li>
 * <li>Filtros por status, prioridade e data</li>
 * <li>Estatísticas de tarefas</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@ApplicationScoped
public class TaskRepository {

        private static final Logger logger = LoggerFactory.getLogger(TaskRepository.class);

        @Inject
        private EntityManager entityManager;

        // =========================================================================
        // Operações CRUD
        // =========================================================================

        /**
         * Salva uma nova tarefa no banco de dados.
         * 
         * @param task Tarefa a salvar
         * @return Tarefa salva com ID gerado
         */
        @Transactional
        public Task save(Task task) {
                logger.debug("Salvando nova tarefa: {}", task.getTitle());

                entityManager.persist(task);
                entityManager.flush();

                logger.info("Tarefa salva com ID: {}", task.getId());
                return task;
        }

        /**
         * Busca uma tarefa pelo ID.
         * 
         * @param id ID da tarefa
         * @return Optional contendo a tarefa se encontrada
         */
        public Optional<Task> findById(Long id) {
                logger.debug("Buscando tarefa por ID: {}", id);

                Task task = entityManager.find(Task.class, id);
                return Optional.ofNullable(task);
        }

        /**
         * Atualiza uma tarefa existente.
         * 
         * @param task Tarefa com dados atualizados
         * @return Tarefa atualizada
         */
        @Transactional
        public Task update(Task task) {
                logger.debug("Atualizando tarefa: id={}", task.getId());

                Task updated = entityManager.merge(task);
                entityManager.flush();

                logger.debug("Tarefa atualizada com sucesso");
                return updated;
        }

        /**
         * Remove uma tarefa do banco de dados.
         * 
         * @param id ID da tarefa a remover
         * @return true se removida com sucesso
         */
        @Transactional
        public boolean delete(Long id) {
                logger.debug("Removendo tarefa: id={}", id);

                Task task = entityManager.find(Task.class, id);
                if (task != null) {
                        entityManager.remove(task);
                        logger.info("Tarefa removida: id={}", id);
                        return true;
                }

                logger.warn("Tarefa não encontrada para remoção: id={}", id);
                return false;
        }

        // =========================================================================
        // Consultas por Usuário
        // =========================================================================

        /**
         * Lista todas as tarefas de um usuário.
         * 
         * @param userId ID do usuário
         * @return Lista de tarefas do usuário
         */
        public List<Task> findByUserId(Long userId) {
                logger.debug("Listando tarefas do usuário: {}", userId);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId " +
                                                "ORDER BY t.priority DESC, t.dueDate ASC NULLS LAST, t.createdAt DESC",
                                Task.class);
                query.setParameter("userId", userId);

                return query.getResultList();
        }

        /**
         * Lista tarefas de um usuário filtradas por status.
         * 
         * @param userId ID do usuário
         * @param status Status desejado
         * @return Lista de tarefas filtradas
         */
        public List<Task> findByUserIdAndStatus(Long userId, Status status) {
                logger.debug("Listando tarefas do usuário {} com status {}", userId, status);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId AND t.status = :status " +
                                                "ORDER BY t.priority DESC, t.dueDate ASC NULLS LAST",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("status", status);

                return query.getResultList();
        }

        /**
         * Lista tarefas de um usuário filtradas por prioridade.
         * 
         * @param userId   ID do usuário
         * @param priority Prioridade desejada
         * @return Lista de tarefas filtradas
         */
        public List<Task> findByUserIdAndPriority(Long userId, Priority priority) {
                logger.debug("Listando tarefas do usuário {} com prioridade {}", userId, priority);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId AND t.priority = :priority " +
                                                "ORDER BY t.dueDate ASC NULLS LAST, t.createdAt DESC",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("priority", priority);

                return query.getResultList();
        }

        /**
         * Lista tarefas ativas (não concluídas e não canceladas) de um usuário.
         * 
         * @param userId ID do usuário
         * @return Lista de tarefas ativas
         */
        public List<Task> findActiveByUserId(Long userId) {
                logger.debug("Listando tarefas ativas do usuário: {}", userId);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId " +
                                                "AND t.status NOT IN (:completedStatus, :cancelledStatus) " +
                                                "ORDER BY t.priority DESC, t.dueDate ASC NULLS LAST",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("completedStatus", Status.COMPLETED);
                query.setParameter("cancelledStatus", Status.CANCELLED);

                return query.getResultList();
        }

        // =========================================================================
        // Consultas por Data
        // =========================================================================

        /**
         * Lista tarefas que vencem hoje.
         * 
         * @param userId ID do usuário
         * @return Lista de tarefas que vencem hoje
         */
        public List<Task> findDueToday(Long userId) {
                logger.debug("Listando tarefas que vencem hoje para usuário: {}", userId);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId " +
                                                "AND t.dueDate = :today AND t.status != :completedStatus " +
                                                "ORDER BY t.priority DESC",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("today", LocalDate.now());
                query.setParameter("completedStatus", Status.COMPLETED);

                return query.getResultList();
        }

        /**
         * Lista tarefas atrasadas (data de vencimento anterior a hoje).
         * 
         * @param userId ID do usuário
         * @return Lista de tarefas atrasadas
         */
        public List<Task> findOverdue(Long userId) {
                logger.debug("Listando tarefas atrasadas para usuário: {}", userId);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId " +
                                                "AND t.dueDate < :today AND t.status NOT IN (:completedStatus, :cancelledStatus) "
                                                +
                                                "ORDER BY t.dueDate ASC, t.priority DESC",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("today", LocalDate.now());
                query.setParameter("completedStatus", Status.COMPLETED);
                query.setParameter("cancelledStatus", Status.CANCELLED);

                return query.getResultList();
        }

        /**
         * Lista tarefas que vencem em um período.
         * 
         * @param userId    ID do usuário
         * @param startDate Data inicial
         * @param endDate   Data final
         * @return Lista de tarefas no período
         */
        public List<Task> findByUserIdAndDueDateBetween(Long userId, LocalDate startDate, LocalDate endDate) {
                logger.debug("Listando tarefas do usuário {} entre {} e {}", userId, startDate, endDate);

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId " +
                                                "AND t.dueDate BETWEEN :startDate AND :endDate " +
                                                "ORDER BY t.dueDate ASC, t.priority DESC",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("startDate", startDate);
                query.setParameter("endDate", endDate);

                return query.getResultList();
        }

        // =========================================================================
        // Estatísticas
        // =========================================================================

        /**
         * Conta o total de tarefas de um usuário.
         * 
         * @param userId ID do usuário
         * @return Número total de tarefas
         */
        public long countByUserId(Long userId) {
                TypedQuery<Long> query = entityManager.createQuery(
                                "SELECT COUNT(t) FROM Task t WHERE t.user.id = :userId", Long.class);
                query.setParameter("userId", userId);

                return query.getSingleResult();
        }

        /**
         * Conta tarefas por status de um usuário.
         * 
         * @param userId ID do usuário
         * @param status Status a contar
         * @return Número de tarefas com o status
         */
        public long countByUserIdAndStatus(Long userId, Status status) {
                TypedQuery<Long> query = entityManager.createQuery(
                                "SELECT COUNT(t) FROM Task t WHERE t.user.id = :userId AND t.status = :status",
                                Long.class);
                query.setParameter("userId", userId);
                query.setParameter("status", status);

                return query.getSingleResult();
        }

        /**
         * Conta tarefas atrasadas de um usuário.
         * 
         * @param userId ID do usuário
         * @return Número de tarefas atrasadas
         */
        public long countOverdue(Long userId) {
                TypedQuery<Long> query = entityManager.createQuery(
                                "SELECT COUNT(t) FROM Task t WHERE t.user.id = :userId " +
                                                "AND t.dueDate < :today AND t.status NOT IN (:completedStatus, :cancelledStatus)",
                                Long.class);
                query.setParameter("userId", userId);
                query.setParameter("today", LocalDate.now());
                query.setParameter("completedStatus", Status.COMPLETED);
                query.setParameter("cancelledStatus", Status.CANCELLED);

                return query.getSingleResult();
        }

        // =========================================================================
        // Busca por Texto
        // =========================================================================

        /**
         * Busca tarefas por texto no título ou descrição.
         * 
         * @param userId     ID do usuário
         * @param searchText Texto a buscar
         * @return Lista de tarefas encontradas
         */
        public List<Task> searchByText(Long userId, String searchText) {
                logger.debug("Buscando tarefas do usuário {} com texto: {}", userId, searchText);

                String pattern = "%" + searchText.toLowerCase() + "%";

                TypedQuery<Task> query = entityManager.createQuery(
                                "SELECT t FROM Task t WHERE t.user.id = :userId " +
                                                "AND (LOWER(t.title) LIKE :pattern OR LOWER(t.description) LIKE :pattern) "
                                                +
                                                "ORDER BY t.createdAt DESC",
                                Task.class);
                query.setParameter("userId", userId);
                query.setParameter("pattern", pattern);

                return query.getResultList();
        }
}
