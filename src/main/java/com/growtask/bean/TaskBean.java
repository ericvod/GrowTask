package com.growtask.bean;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.annotation.PostConstruct;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import javax.faces.view.ViewScoped;
import javax.inject.Inject;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.Task;
import com.growtask.model.Task.Priority;
import com.growtask.model.Task.Status;
import com.growtask.service.TaskService;

/**
 * Managed Bean para gerenciamento de tarefas.
 * 
 * <p>
 * Este bean é responsável por todas as operações de CRUD de tarefas
 * e interações com a interface do usuário.
 * </p>
 * 
 * <h3>Funcionalidades:</h3>
 * <ul>
 * <li>Listar tarefas do usuário logado</li>
 * <li>Criar novas tarefas</li>
 * <li>Editar tarefas existentes</li>
 * <li>Excluir tarefas</li>
 * <li>Marcar como concluída/pendente</li>
 * <li>Filtrar por status e prioridade</li>
 * </ul>
 * 
 * <h3>Uso em XHTML:</h3>
 * 
 * <pre>
 * &lt;p:dataTable value="#{taskBean.tasks}" var="task"&gt;
 *     &lt;p:column headerText="Título"&gt;
 *         &lt;h:outputText value="#{task.title}" /&gt;
 *     &lt;/p:column&gt;
 * &lt;/p:dataTable&gt;
 * </pre>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@ViewScoped
public class TaskBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger logger = LoggerFactory.getLogger(TaskBean.class);

    // =========================================================================
    // Injeções
    // =========================================================================

    @Inject
    private TaskService taskService;

    @Inject
    private UserSessionBean userSessionBean;

    // =========================================================================
    // Campos - Lista de Tarefas
    // =========================================================================

    /** Lista de tarefas carregadas */
    private List<Task> tasks;

    /** Lista filtrada de tarefas */
    private List<Task> filteredTasks;

    /** Flag indicando se as tasks já foram carregadas */
    private boolean tasksLoaded = false;

    // =========================================================================
    // Campos - Tarefa em Edição/Criação
    // =========================================================================

    /** Tarefa sendo editada ou criada */
    private Task selectedTask;

    /** Flag indicando se é uma nova tarefa */
    private boolean newTask;

    // =========================================================================
    // Campos - Filtros
    // =========================================================================

    /** Filtro por status */
    private Status filterStatus;

    /** Filtro por prioridade */
    private Priority filterPriority;

    /** Filtro por texto (busca) */
    private String filterText;

    /** Mostrar tarefas concluídas */
    private boolean showCompleted = false;

    // =========================================================================
    // Inicialização
    // =========================================================================

    /**
     * Construtor padrão.
     */
    public TaskBean() {
    }

    /**
     * Inicialização pós-construção.
     * Prepara o bean mas não carrega tasks ainda (lazy loading).
     */
    @PostConstruct
    public void init() {
        logger.debug("Inicializando TaskBean");
        // NÃO carrega tasks aqui - será feito no getter (lazy)
        prepareNewTask();
    }

    /**
     * Carrega as tarefas do usuário logado.
     */
    public void loadTasks() {
        logger.debug("Carregando tarefas do usuário");

        Long userId = userSessionBean.getUserId();
        logger.debug("UserId obtido do userSessionBean: {}", userId);

        if (userId != null) {
            tasks = taskService.findByUserId(userId);
            applyFilters();
            tasksLoaded = true;
            logger.info("Carregadas {} tarefas para o usuário {}", tasks.size(), userId);
        } else {
            tasks = new ArrayList<>();
            filteredTasks = new ArrayList<>();
            tasksLoaded = false;
            logger.warn("Usuário não logado (userId null), lista de tarefas vazia");
        }
    }

    /**
     * Garante que as tasks estão carregadas (lazy loading).
     * Chama loadTasks() apenas uma vez, na primeira vez que for necessário.
     */
    private void ensureTasksLoaded() {
        if (!tasksLoaded) {
            logger.debug("Tasks não carregadas ainda, carregando agora (lazy)");
            loadTasks();
        }
    }

    // =========================================================================
    // Ações - CRUD
    // =========================================================================

    /**
     * Prepara uma nova tarefa para criação.
     */
    public void prepareNewTask() {
        logger.debug("Preparando nova tarefa");
        selectedTask = new Task();
        selectedTask.setPriority(Priority.MEDIUM);
        selectedTask.setStatus(Status.PENDING);
        newTask = true;
    }

    /**
     * Prepara uma tarefa para edição.
     * 
     * @param task Tarefa a editar
     */
    public void prepareEditTask(Task task) {
        logger.debug("Preparando edição da tarefa: id={}", task.getId());
        selectedTask = task;
        newTask = false;
    }

    /**
     * Salva a tarefa (nova ou existente).
     */
    public void saveTask() {
        logger.info("Salvando tarefa: {}", selectedTask.getTitle());

        try {
            // Validar se usuário está logado
            if (!userSessionBean.isLoggedIn() || userSessionBean.getUserId() == null) {
                logger.error("Tentativa de salvar tarefa sem usuário logado");
                addMessage(FacesMessage.SEVERITY_ERROR, "Erro", "Você precisa estar logado para salvar tarefas");
                return;
            }

            if (newTask) {
                // Nova tarefa
                Task created = taskService.createTask(selectedTask, userSessionBean.getUserId());
                addMessage(FacesMessage.SEVERITY_INFO, "Sucesso", "Tarefa criada com sucesso!");
                logger.info("Tarefa criada: id={}", created.getId());
            } else {
                // Atualização
                Task updated = taskService.updateTask(selectedTask);
                addMessage(FacesMessage.SEVERITY_INFO, "Sucesso", "Tarefa atualizada com sucesso!");
                logger.info("Tarefa atualizada: id={}", updated.getId());
            }

            // Força reload das tasks
            tasksLoaded = false;
            loadTasks();
            prepareNewTask();

        } catch (Exception e) {
            logger.error("Erro ao salvar tarefa: {}", e.getMessage(), e);
            addMessage(FacesMessage.SEVERITY_ERROR, "Erro", "Erro ao salvar tarefa: " + e.getMessage());
        }
    }

    /**
     * Exclui uma tarefa.
     * 
     * @param task Tarefa a excluir
     */
    public void deleteTask(Task task) {
        logger.info("Excluindo tarefa: id={}", task.getId());

        try {
            taskService.deleteTask(task.getId());

            // Força reload das tasks
            tasksLoaded = false;
            loadTasks();

            addMessage(FacesMessage.SEVERITY_INFO, "Sucesso", "Tarefa excluída com sucesso!");
            logger.info("Tarefa excluída: id={}", task.getId());

        } catch (Exception e) {
            logger.error("Erro ao excluir tarefa: {}", e.getMessage(), e);
            addMessage(FacesMessage.SEVERITY_ERROR, "Erro", "Erro ao excluir tarefa: " + e.getMessage());
        }
    }

    // =========================================================================
    // Ações - Status
    // =========================================================================

    /**
     * Alterna o status de conclusão de uma tarefa.
     * 
     * @param task Tarefa
     */
    public void toggleComplete(Task task) {
        logger.debug("Alternando status da tarefa: id={}", task.getId());

        try {
            if (task.isCompleted()) {
                task.reopen();
            } else {
                task.complete();
            }

            taskService.updateTask(task);

            // Força reload das tasks
            tasksLoaded = false;
            loadTasks();

            String message = task.isCompleted() ? "Tarefa concluída!" : "Tarefa reaberta!";
            addMessage(FacesMessage.SEVERITY_INFO, "Sucesso", message);

        } catch (Exception e) {
            logger.error("Erro ao alterar status: {}", e.getMessage(), e);
            addMessage(FacesMessage.SEVERITY_ERROR, "Erro", "Erro ao alterar status da tarefa");
        }
    }

    /**
     * Marca uma tarefa como em andamento.
     * 
     * @param task Tarefa
     */
    public void startProgress(Task task) {
        logger.debug("Iniciando tarefa: id={}", task.getId());

        try {
            task.startProgress();
            taskService.updateTask(task);

            // Força reload das tasks
            tasksLoaded = false;
            loadTasks();

            addMessage(FacesMessage.SEVERITY_INFO, "Sucesso", "Tarefa iniciada!");

        } catch (Exception e) {
            logger.error("Erro ao iniciar tarefa: {}", e.getMessage(), e);
        }
    }

    // =========================================================================
    // Filtros
    // =========================================================================

    /**
     * Aplica os filtros à lista de tarefas.
     */
    public void applyFilters() {
        logger.debug("Aplicando filtros: status={}, priority={}, text={}, showCompleted={}",
                filterStatus, filterPriority, filterText, showCompleted);

        if (tasks == null) {
            filteredTasks = new ArrayList<>();
            return;
        }

        filteredTasks = tasks.stream()
                .filter(task -> {
                    // Filtro de tarefas concluídas
                    if (!showCompleted && task.isCompleted()) {
                        return false;
                    }

                    // Filtro por status
                    if (filterStatus != null && task.getStatus() != filterStatus) {
                        return false;
                    }

                    // Filtro por prioridade
                    if (filterPriority != null && task.getPriority() != filterPriority) {
                        return false;
                    }

                    // Filtro por texto
                    if (filterText != null && !filterText.isEmpty()) {
                        String search = filterText.toLowerCase();
                        boolean matchTitle = task.getTitle() != null &&
                                task.getTitle().toLowerCase().contains(search);
                        boolean matchDesc = task.getDescription() != null &&
                                task.getDescription().toLowerCase().contains(search);
                        return matchTitle || matchDesc;
                    }

                    return true;
                })
                .collect(Collectors.toList());

        logger.debug("Filtro aplicado: {} de {} tarefas", filteredTasks.size(), tasks.size());
    }

    /**
     * Limpa todos os filtros.
     */
    public void clearFilters() {
        filterStatus = null;
        filterPriority = null;
        filterText = null;
        showCompleted = false;
        applyFilters();
    }

    // =========================================================================
    // Métodos de Estatísticas
    // =========================================================================

    /**
     * Retorna o total de tarefas.
     * 
     * @return Total de tarefas
     */
    public int getTotalTasks() {
        ensureTasksLoaded();
        return tasks != null ? tasks.size() : 0;
    }

    /**
     * Retorna o número de tarefas pendentes.
     * 
     * @return Tarefas pendentes
     */
    public long getPendingCount() {
        ensureTasksLoaded();
        return tasks != null ? tasks.stream()
                .filter(t -> t.getStatus() == Status.PENDING)
                .count() : 0;
    }

    /**
     * Retorna o número de tarefas em andamento.
     * 
     * @return Tarefas em andamento
     */
    public long getInProgressCount() {
        ensureTasksLoaded();
        return tasks != null ? tasks.stream()
                .filter(t -> t.getStatus() == Status.IN_PROGRESS)
                .count() : 0;
    }

    /**
     * Retorna o número de tarefas concluídas.
     * 
     * @return Tarefas concluídas
     */
    public long getCompletedCount() {
        ensureTasksLoaded();
        return tasks != null ? tasks.stream()
                .filter(Task::isCompleted)
                .count() : 0;
    }

    /**
     * Retorna o número de tarefas atrasadas.
     * 
     * @return Tarefas atrasadas
     */
    public long getOverdueCount() {
        ensureTasksLoaded();
        return tasks != null ? tasks.stream()
                .filter(Task::isOverdue)
                .count() : 0;
    }

    /**
     * Retorna o número de tarefas que vencem hoje.
     * 
     * @return Tarefas que vencem hoje
     */
    public long getDueTodayCount() {
        ensureTasksLoaded();
        return tasks != null ? tasks.stream()
                .filter(Task::isDueToday)
                .count() : 0;
    }

    // =========================================================================
    // Métodos de Apoio para UI
    // =========================================================================

    /**
     * Retorna todos os valores possíveis de status.
     * 
     * @return Array de Status
     */
    public Status[] getStatusValues() {
        return Status.values();
    }

    /**
     * Retorna todos os valores possíveis de prioridade.
     * 
     * @return Array de Priority
     */
    public Priority[] getPriorityValues() {
        return Priority.values();
    }

    /**
     * Retorna a data de hoje (para validação de data mínima).
     * 
     * @return Data atual
     */
    public LocalDate getToday() {
        return LocalDate.now();
    }

    /**
     * Adiciona uma mensagem ao FacesContext.
     * 
     * @param severity Severidade
     * @param summary  Resumo
     * @param detail   Detalhe
     */
    private void addMessage(FacesMessage.Severity severity, String summary, String detail) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(severity, summary, detail));
    }

    // =========================================================================
    // Getters e Setters
    // =========================================================================

    public List<Task> getTasks() {
        ensureTasksLoaded();
        return tasks;
    }

    public void setTasks(List<Task> tasks) {
        this.tasks = tasks;
    }

    public List<Task> getFilteredTasks() {
        ensureTasksLoaded();
        return filteredTasks;
    }

    public void setFilteredTasks(List<Task> filteredTasks) {
        this.filteredTasks = filteredTasks;
    }

    public Task getSelectedTask() {
        return selectedTask;
    }

    public void setSelectedTask(Task selectedTask) {
        this.selectedTask = selectedTask;
    }

    public boolean isNewTask() {
        return newTask;
    }

    public void setNewTask(boolean newTask) {
        this.newTask = newTask;
    }

    public Status getFilterStatus() {
        return filterStatus;
    }

    public void setFilterStatus(Status filterStatus) {
        this.filterStatus = filterStatus;
    }

    public Priority getFilterPriority() {
        return filterPriority;
    }

    public void setFilterPriority(Priority filterPriority) {
        this.filterPriority = filterPriority;
    }

    public String getFilterText() {
        return filterText;
    }

    public void setFilterText(String filterText) {
        this.filterText = filterText;
    }

    public boolean isShowCompleted() {
        return showCompleted;
    }

    public void setShowCompleted(boolean showCompleted) {
        this.showCompleted = showCompleted;
    }
}
