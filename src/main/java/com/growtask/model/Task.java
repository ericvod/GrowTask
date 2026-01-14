package com.growtask.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;

/**
 * Entidade JPA que representa uma tarefa (todo item) do sistema.
 * 
 * <p>
 * Uma tarefa pertence a um usuário e contém informações como
 * título, descrição, data de vencimento, prioridade e status.
 * </p>
 * 
 * <h3>Status possíveis:</h3>
 * <ul>
 * <li>{@code PENDING} - Tarefa pendente</li>
 * <li>{@code IN_PROGRESS} - Em andamento</li>
 * <li>{@code COMPLETED} - Concluída</li>
 * <li>{@code CANCELLED} - Cancelada</li>
 * </ul>
 * 
 * <h3>Prioridades:</h3>
 * <ul>
 * <li>{@code LOW} - Baixa prioridade</li>
 * <li>{@code MEDIUM} - Média prioridade</li>
 * <li>{@code HIGH} - Alta prioridade</li>
 * <li>{@code URGENT} - Urgente</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Entity
@Table(name = "tasks")
public class Task implements Serializable {

    private static final long serialVersionUID = 1L;

    // =========================================================================
    // Enums
    // =========================================================================

    /**
     * Status possíveis de uma tarefa.
     */
    public enum Status {
        /** Tarefa pendente, ainda não iniciada */
        PENDING("Pendente", "secondary"),

        /** Tarefa em andamento */
        IN_PROGRESS("Em Andamento", "info"),

        /** Tarefa concluída */
        COMPLETED("Concluída", "success"),

        /** Tarefa cancelada */
        CANCELLED("Cancelada", "danger");

        private final String label;
        private final String cssClass;

        Status(String label, String cssClass) {
            this.label = label;
            this.cssClass = cssClass;
        }

        public String getLabel() {
            return label;
        }

        public String getCssClass() {
            return cssClass;
        }
    }

    /**
     * Níveis de prioridade de uma tarefa.
     */
    public enum Priority {
        /** Baixa prioridade */
        LOW("Baixa", "success", 1),

        /** Média prioridade */
        MEDIUM("Média", "info", 2),

        /** Alta prioridade */
        HIGH("Alta", "warning", 3),

        /** Urgente */
        URGENT("Urgente", "danger", 4);

        private final String label;
        private final String cssClass;
        private final int order;

        Priority(String label, String cssClass, int order) {
            this.label = label;
            this.cssClass = cssClass;
            this.order = order;
        }

        public String getLabel() {
            return label;
        }

        public String getCssClass() {
            return cssClass;
        }

        public int getOrder() {
            return order;
        }
    }

    // =========================================================================
    // Campos - Identificação
    // =========================================================================

    /**
     * ID único da tarefa (auto-gerado).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // =========================================================================
    // Campos - Conteúdo da Tarefa
    // =========================================================================

    /**
     * Título da tarefa (obrigatório).
     */
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    /**
     * Descrição detalhada da tarefa (opcional).
     */
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // =========================================================================
    // Campos - Status e Prioridade
    // =========================================================================

    /**
     * Status atual da tarefa.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.PENDING;

    /**
     * Prioridade da tarefa.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private Priority priority = Priority.MEDIUM;

    // =========================================================================
    // Campos - Datas
    // =========================================================================

    /**
     * Data de vencimento da tarefa (opcional).
     */
    @Column(name = "due_date")
    private LocalDate dueDate;

    /**
     * Data e hora de conclusão da tarefa.
     */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /**
     * Data e hora de criação do registro.
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Data e hora da última atualização.
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // =========================================================================
    // Relacionamentos
    // =========================================================================

    /**
     * Usuário proprietário da tarefa.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // =========================================================================
    // Construtores
    // =========================================================================

    /**
     * Construtor padrão.
     * Necessário para JPA.
     */
    public Task() {
    }

    /**
     * Construtor com título.
     * 
     * @param title Título da tarefa
     */
    public Task(String title) {
        this.title = title;
    }

    /**
     * Construtor completo.
     * 
     * @param title       Título da tarefa
     * @param description Descrição
     * @param priority    Prioridade
     * @param dueDate     Data de vencimento
     */
    public Task(String title, String description, Priority priority, LocalDate dueDate) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.dueDate = dueDate;
    }

    // =========================================================================
    // Callbacks JPA
    // =========================================================================

    /**
     * Callback executado antes de persistir o registro.
     */
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;

        if (this.status == null) {
            this.status = Status.PENDING;
        }
        if (this.priority == null) {
            this.priority = Priority.MEDIUM;
        }
    }

    /**
     * Callback executado antes de atualizar o registro.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // =========================================================================
    // Métodos de Negócio
    // =========================================================================

    /**
     * Marca a tarefa como concluída.
     */
    public void complete() {
        this.status = Status.COMPLETED;
        this.completedAt = LocalDateTime.now();
    }

    /**
     * Marca a tarefa como em andamento.
     */
    public void startProgress() {
        this.status = Status.IN_PROGRESS;
        this.completedAt = null;
    }

    /**
     * Reabre uma tarefa (volta para pendente).
     */
    public void reopen() {
        this.status = Status.PENDING;
        this.completedAt = null;
    }

    /**
     * Cancela a tarefa.
     */
    public void cancel() {
        this.status = Status.CANCELLED;
    }

    /**
     * Verifica se a tarefa está atrasada.
     * 
     * @return true se a tarefa está atrasada
     */
    public boolean isOverdue() {
        if (dueDate == null) {
            return false;
        }
        if (status == Status.COMPLETED || status == Status.CANCELLED) {
            return false;
        }
        return LocalDate.now().isAfter(dueDate);
    }

    /**
     * Verifica se a tarefa vence hoje.
     * 
     * @return true se vence hoje
     */
    public boolean isDueToday() {
        if (dueDate == null) {
            return false;
        }
        return LocalDate.now().equals(dueDate);
    }

    /**
     * Verifica se a tarefa está concluída.
     * 
     * @return true se concluída
     */
    public boolean isCompleted() {
        return status == Status.COMPLETED;
    }

    /**
     * Verifica se a tarefa está ativa (não concluída nem cancelada).
     * 
     * @return true se ativa
     */
    public boolean isActive() {
        return status == Status.PENDING || status == Status.IN_PROGRESS;
    }

    /**
     * Retorna uma classe CSS para indicar o status visual da tarefa.
     * 
     * @return Classe CSS
     */
    public String getStatusCssClass() {
        if (isOverdue()) {
            return "danger";
        }
        if (isDueToday()) {
            return "warning";
        }
        return status.getCssClass();
    }

    /**
     * Retorna o título truncado para exibição em listas.
     * 
     * @param maxLength Tamanho máximo
     * @return Título truncado
     */
    public String getTruncatedTitle(int maxLength) {
        if (title == null || title.length() <= maxLength) {
            return title;
        }
        return title.substring(0, maxLength - 3) + "...";
    }

    // =========================================================================
    // Getters e Setters
    // =========================================================================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    // =========================================================================
    // Object methods
    // =========================================================================

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Task task = (Task) o;
        return Objects.equals(id, task.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Task{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", status=" + status +
                ", priority=" + priority +
                ", dueDate=" + dueDate +
                ", userId=" + (user != null ? user.getId() : null) +
                '}';
    }
}
