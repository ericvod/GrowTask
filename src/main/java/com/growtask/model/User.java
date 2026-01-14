package com.growtask.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.OneToMany;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;

/**
 * Entidade JPA que representa um usuário do sistema.
 * 
 * <p>
 * Um usuário é criado automaticamente após a primeira autenticação
 * bem-sucedida via Google OAuth. Os dados básicos são obtidos do perfil
 * do Google e armazenados localmente.
 * </p>
 * 
 * <h3>Campos do Google:</h3>
 * <ul>
 * <li>{@code googleId} - ID único do Google (imutável)</li>
 * <li>{@code email} - Email do Google</li>
 * <li>{@code name} - Nome completo</li>
 * <li>{@code pictureUrl} - URL da foto de perfil</li>
 * </ul>
 * 
 * <h3>Campos locais:</h3>
 * <ul>
 * <li>{@code id} - ID interno do sistema</li>
 * <li>{@code active} - Status do usuário</li>
 * <li>{@code createdAt} - Data de criação</li>
 * <li>{@code lastLoginAt} - Último acesso</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Entity
@Table(name = "users")
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    // =========================================================================
    // Campos - Identificação
    // =========================================================================

    /**
     * ID interno do usuário (auto-gerado).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /**
     * ID único do usuário no Google.
     * Este é o identificador principal para autenticação OAuth.
     */
    @Column(name = "google_id", nullable = false, unique = true, length = 50)
    private String googleId;

    // =========================================================================
    // Campos - Dados do Perfil (do Google)
    // =========================================================================

    /**
     * Email do usuário (do Google).
     */
    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    /**
     * Nome completo do usuário.
     */
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    /**
     * Primeiro nome do usuário.
     */
    @Column(name = "given_name", length = 100)
    private String givenName;

    /**
     * Sobrenome do usuário.
     */
    @Column(name = "family_name", length = 100)
    private String familyName;

    /**
     * URL da foto de perfil do Google.
     */
    @Column(name = "picture_url", length = 500)
    private String pictureUrl;

    /**
     * Localidade do usuário (ex: "pt-BR").
     */
    @Column(name = "locale", length = 10)
    private String locale;

    // =========================================================================
    // Campos - Status e Controle
    // =========================================================================

    /**
     * Indica se o usuário está ativo.
     * Usuários inativos não podem fazer login.
     */
    @Column(name = "active", nullable = false)
    private boolean active = true;

    /**
     * Indica se o email foi verificado pelo Google.
     */
    @Column(name = "email_verified")
    private boolean emailVerified;

    // =========================================================================
    // Campos - Timestamps
    // =========================================================================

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

    /**
     * Data e hora do último login.
     */
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    // =========================================================================
    // Relacionamentos
    // =========================================================================

    /**
     * Lista de tarefas do usuário.
     * Relacionamento um-para-muitos com cascade.
     */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Task> tasks = new ArrayList<>();

    // =========================================================================
    // Construtores
    // =========================================================================

    /**
     * Construtor padrão.
     * Necessário para JPA.
     */
    public User() {
    }

    /**
     * Construtor com campos obrigatórios.
     * 
     * @param googleId ID do Google
     * @param email    Email do usuário
     * @param name     Nome completo
     */
    public User(String googleId, String email, String name) {
        this.googleId = googleId;
        this.email = email;
        this.name = name;
    }

    // =========================================================================
    // Callbacks JPA
    // =========================================================================

    /**
     * Callback executado antes de persistir o registro.
     * Define a data de criação e atualização.
     */
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        this.lastLoginAt = now;
    }

    /**
     * Callback executado antes de atualizar o registro.
     * Atualiza a data de modificação.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // =========================================================================
    // Métodos de Negócio
    // =========================================================================

    /**
     * Atualiza os dados do usuário com informações do Google.
     * Chamado a cada login para manter os dados sincronizados.
     * 
     * @param googleUserInfo Informações do Google
     */
    public void updateFromGoogleInfo(GoogleUserInfo googleUserInfo) {
        if (googleUserInfo == null) {
            return;
        }

        // Atualiza apenas campos que podem mudar
        this.email = googleUserInfo.getEmail();
        this.name = googleUserInfo.getName();
        this.givenName = googleUserInfo.getGivenName();
        this.familyName = googleUserInfo.getFamilyName();
        this.pictureUrl = googleUserInfo.getPicture();
        this.locale = googleUserInfo.getLocale();
        this.emailVerified = googleUserInfo.isVerifiedEmail();
    }

    /**
     * Registra um novo login do usuário.
     * Atualiza a data do último acesso.
     */
    public void recordLogin() {
        this.lastLoginAt = LocalDateTime.now();
    }

    /**
     * Adiciona uma tarefa ao usuário.
     * 
     * @param task Tarefa a adicionar
     */
    public void addTask(Task task) {
        tasks.add(task);
        task.setUser(this);
    }

    /**
     * Remove uma tarefa do usuário.
     * 
     * @param task Tarefa a remover
     */
    public void removeTask(Task task) {
        tasks.remove(task);
        task.setUser(null);
    }

    /**
     * Retorna as iniciais do usuário para uso em avatares.
     * 
     * @return Iniciais do nome
     */
    public String getInitials() {
        if (name == null || name.trim().isEmpty()) {
            return email != null ? email.substring(0, 1).toUpperCase() : "?";
        }

        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }

        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }

    /**
     * Retorna o nome de exibição (primeiro nome ou parte do email).
     * 
     * @return Nome curto para exibição
     */
    public String getDisplayName() {
        if (givenName != null && !givenName.trim().isEmpty()) {
            return givenName;
        }
        if (name != null && !name.trim().isEmpty()) {
            return name.split("\\s+")[0];
        }
        if (email != null) {
            return email.split("@")[0];
        }
        return "Usuário";
    }

    // =========================================================================
    // Factory Method
    // =========================================================================

    /**
     * Cria um novo usuário a partir das informações do Google.
     * 
     * @param googleUserInfo Informações retornadas pelo Google
     * @return Novo objeto User populado
     */
    public static User fromGoogleUserInfo(GoogleUserInfo googleUserInfo) {
        User user = new User();
        user.setGoogleId(googleUserInfo.getId());
        user.setEmail(googleUserInfo.getEmail());
        user.setName(googleUserInfo.getName());
        user.setGivenName(googleUserInfo.getGivenName());
        user.setFamilyName(googleUserInfo.getFamilyName());
        user.setPictureUrl(googleUserInfo.getPicture());
        user.setLocale(googleUserInfo.getLocale());
        user.setEmailVerified(googleUserInfo.isVerifiedEmail());
        user.setActive(true);
        return user;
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

    public String getGoogleId() {
        return googleId;
    }

    public void setGoogleId(String googleId) {
        this.googleId = googleId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGivenName() {
        return givenName;
    }

    public void setGivenName(String givenName) {
        this.givenName = givenName;
    }

    public String getFamilyName() {
        return familyName;
    }

    public void setFamilyName(String familyName) {
        this.familyName = familyName;
    }

    public String getPictureUrl() {
        return pictureUrl;
    }

    public void setPictureUrl(String pictureUrl) {
        this.pictureUrl = pictureUrl;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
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

    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public List<Task> getTasks() {
        return tasks;
    }

    public void setTasks(List<Task> tasks) {
        this.tasks = tasks;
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
        User user = (User) o;
        return Objects.equals(googleId, user.googleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(googleId);
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", googleId='" + googleId + '\'' +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", active=" + active +
                ", lastLoginAt=" + lastLoginAt +
                '}';
    }
}
