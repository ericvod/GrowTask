package com.growtask.service;

import java.util.List;
import java.util.Optional;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.Task;
import com.growtask.model.Task.Priority;
import com.growtask.model.Task.Status;
import com.growtask.model.User;
import com.growtask.repository.TaskRepository;
import com.growtask.repository.UserRepository;

/**
 * Serviço para gerenciamento de tarefas.
 * 
 * <p>
 * Este serviço encapsula a lógica de negócio relacionada a tarefas,
 * incluindo criação, atualização, exclusão e consultas.
 * </p>
 * 
 * <h3>Responsabilidades:</h3>
 * <ul>
 * <li>Validação de dados de tarefas</li>
 * <li>Associação de tarefas a usuários</li>
 * <li>Operações de CRUD</li>
 * <li>Filtros e buscas</li>
 * <li>Estatísticas</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@ApplicationScoped
public class TaskService {

    private static final Logger logger = LoggerFactory.getLogger(TaskService.class);

    @Inject
    private TaskRepository taskRepository;

    @Inject
    private UserRepository userRepository;

    // =========================================================================
    // Operações CRUD
    // =========================================================================

    /**
     * Cria uma nova tarefa para um usuário.
     * 
     * @param task   Tarefa a criar
     * @param userId ID do usuário proprietário
     * @return Tarefa criada com ID
     * @throws IllegalArgumentException se os dados forem inválidos
     */
    public Task createTask(Task task, Long userId) {
        logger.info("Criando tarefa '{}' para usuário {}", task.getTitle(), userId);

        // Valida a tarefa
        validateTask(task);

        // Busca o usuário
        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            throw new IllegalArgumentException("Usuário não encontrado: " + userId);
        }

        // Associa ao usuário
        User user = userOpt.get();
        task.setUser(user);

        // Define valores padrão se necessário
        if (task.getStatus() == null) {
            task.setStatus(Status.PENDING);
        }
        if (task.getPriority() == null) {
            task.setPriority(Priority.MEDIUM);
        }

        // Salva a tarefa
        Task saved = taskRepository.save(task);
        logger.info("Tarefa criada com ID: {}", saved.getId());

        return saved;
    }

    /**
     * Busca uma tarefa pelo ID.
     * 
     * @param id ID da tarefa
     * @return Optional contendo a tarefa se encontrada
     */
    public Optional<Task> findById(Long id) {
        logger.debug("Buscando tarefa por ID: {}", id);
        return taskRepository.findById(id);
    }

    /**
     * Atualiza uma tarefa existente.
     * 
     * @param task Tarefa com dados atualizados
     * @return Tarefa atualizada
     * @throws IllegalArgumentException se os dados forem inválidos
     */
    public Task updateTask(Task task) {
        logger.info("Atualizando tarefa: id={}", task.getId());

        if (task.getId() == null) {
            throw new IllegalArgumentException("ID da tarefa é obrigatório para atualização");
        }

        // Valida a tarefa
        validateTask(task);

        // Atualiza
        Task updated = taskRepository.update(task);
        logger.info("Tarefa atualizada: id={}", updated.getId());

        return updated;
    }

    /**
     * Exclui uma tarefa.
     * 
     * @param id ID da tarefa a excluir
     * @return true se excluída com sucesso
     */
    public boolean deleteTask(Long id) {
        logger.info("Excluindo tarefa: id={}", id);
        return taskRepository.delete(id);
    }

    // =========================================================================
    // Consultas
    // =========================================================================

    /**
     * Lista todas as tarefas de um usuário.
     * 
     * @param userId ID do usuário
     * @return Lista de tarefas
     */
    public List<Task> findByUserId(Long userId) {
        logger.debug("Listando tarefas do usuário: {}", userId);
        return taskRepository.findByUserId(userId);
    }

    /**
     * Lista tarefas ativas (não concluídas/canceladas) de um usuário.
     * 
     * @param userId ID do usuário
     * @return Lista de tarefas ativas
     */
    public List<Task> findActiveByUserId(Long userId) {
        logger.debug("Listando tarefas ativas do usuário: {}", userId);
        return taskRepository.findActiveByUserId(userId);
    }

    /**
     * Lista tarefas por status.
     * 
     * @param userId ID do usuário
     * @param status Status desejado
     * @return Lista de tarefas
     */
    public List<Task> findByUserIdAndStatus(Long userId, Status status) {
        logger.debug("Listando tarefas do usuário {} com status {}", userId, status);
        return taskRepository.findByUserIdAndStatus(userId, status);
    }

    /**
     * Lista tarefas por prioridade.
     * 
     * @param userId   ID do usuário
     * @param priority Prioridade desejada
     * @return Lista de tarefas
     */
    public List<Task> findByUserIdAndPriority(Long userId, Priority priority) {
        logger.debug("Listando tarefas do usuário {} com prioridade {}", userId, priority);
        return taskRepository.findByUserIdAndPriority(userId, priority);
    }

    /**
     * Lista tarefas que vencem hoje.
     * 
     * @param userId ID do usuário
     * @return Lista de tarefas
     */
    public List<Task> findDueToday(Long userId) {
        logger.debug("Listando tarefas que vencem hoje para usuário: {}", userId);
        return taskRepository.findDueToday(userId);
    }

    /**
     * Lista tarefas atrasadas.
     * 
     * @param userId ID do usuário
     * @return Lista de tarefas atrasadas
     */
    public List<Task> findOverdue(Long userId) {
        logger.debug("Listando tarefas atrasadas para usuário: {}", userId);
        return taskRepository.findOverdue(userId);
    }

    /**
     * Busca tarefas por texto.
     * 
     * @param userId     ID do usuário
     * @param searchText Texto a buscar
     * @return Lista de tarefas encontradas
     */
    public List<Task> searchByText(Long userId, String searchText) {
        logger.debug("Buscando tarefas do usuário {} com texto: {}", userId, searchText);
        return taskRepository.searchByText(userId, searchText);
    }

    // =========================================================================
    // Operações de Status
    // =========================================================================

    /**
     * Marca uma tarefa como concluída.
     * 
     * @param taskId ID da tarefa
     * @return Tarefa atualizada
     */
    public Task completeTask(Long taskId) {
        logger.info("Marcando tarefa como concluída: id={}", taskId);

        Optional<Task> taskOpt = taskRepository.findById(taskId);
        if (!taskOpt.isPresent()) {
            throw new IllegalArgumentException("Tarefa não encontrada: " + taskId);
        }

        Task task = taskOpt.get();
        task.complete();

        return taskRepository.update(task);
    }

    /**
     * Reabre uma tarefa (volta para pendente).
     * 
     * @param taskId ID da tarefa
     * @return Tarefa atualizada
     */
    public Task reopenTask(Long taskId) {
        logger.info("Reabrindo tarefa: id={}", taskId);

        Optional<Task> taskOpt = taskRepository.findById(taskId);
        if (!taskOpt.isPresent()) {
            throw new IllegalArgumentException("Tarefa não encontrada: " + taskId);
        }

        Task task = taskOpt.get();
        task.reopen();

        return taskRepository.update(task);
    }

    /**
     * Inicia uma tarefa (marca como em andamento).
     * 
     * @param taskId ID da tarefa
     * @return Tarefa atualizada
     */
    public Task startTask(Long taskId) {
        logger.info("Iniciando tarefa: id={}", taskId);

        Optional<Task> taskOpt = taskRepository.findById(taskId);
        if (!taskOpt.isPresent()) {
            throw new IllegalArgumentException("Tarefa não encontrada: " + taskId);
        }

        Task task = taskOpt.get();
        task.startProgress();

        return taskRepository.update(task);
    }

    /**
     * Cancela uma tarefa.
     * 
     * @param taskId ID da tarefa
     * @return Tarefa atualizada
     */
    public Task cancelTask(Long taskId) {
        logger.info("Cancelando tarefa: id={}", taskId);

        Optional<Task> taskOpt = taskRepository.findById(taskId);
        if (!taskOpt.isPresent()) {
            throw new IllegalArgumentException("Tarefa não encontrada: " + taskId);
        }

        Task task = taskOpt.get();
        task.cancel();

        return taskRepository.update(task);
    }

    // =========================================================================
    // Estatísticas
    // =========================================================================

    /**
     * Conta o total de tarefas de um usuário.
     * 
     * @param userId ID do usuário
     * @return Total de tarefas
     */
    public long countByUserId(Long userId) {
        return taskRepository.countByUserId(userId);
    }

    /**
     * Conta tarefas por status.
     * 
     * @param userId ID do usuário
     * @param status Status
     * @return Número de tarefas
     */
    public long countByStatus(Long userId, Status status) {
        return taskRepository.countByUserIdAndStatus(userId, status);
    }

    /**
     * Conta tarefas atrasadas.
     * 
     * @param userId ID do usuário
     * @return Número de tarefas atrasadas
     */
    public long countOverdue(Long userId) {
        return taskRepository.countOverdue(userId);
    }

    // =========================================================================
    // Validação
    // =========================================================================

    /**
     * Valida os dados de uma tarefa.
     * 
     * @param task Tarefa a validar
     * @throws IllegalArgumentException se os dados forem inválidos
     */
    private void validateTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Tarefa não pode ser nula");
        }

        if (task.getTitle() == null || task.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Título da tarefa é obrigatório");
        }

        if (task.getTitle().length() > 200) {
            throw new IllegalArgumentException("Título não pode exceder 200 caracteres");
        }

        if (task.getDescription() != null && task.getDescription().length() > 2000) {
            throw new IllegalArgumentException("Descrição não pode exceder 2000 caracteres");
        }
    }
}
