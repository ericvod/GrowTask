package com.growtask.service;

import java.util.Optional;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.GoogleUserInfo;
import com.growtask.model.User;
import com.growtask.repository.UserRepository;

/**
 * Serviço para gerenciamento de usuários.
 * 
 * <p>
 * Este serviço é responsável por operações relacionadas a usuários,
 * incluindo criação, busca e atualização de perfis.
 * </p>
 * 
 * <h3>Responsabilidades:</h3>
 * <ul>
 * <li>Criar novos usuários a partir de dados do Google</li>
 * <li>Atualizar dados de usuários existentes</li>
 * <li>Buscar usuários por diversos critérios</li>
 * <li>Registrar logins e atividades</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@ApplicationScoped
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Inject
    private UserRepository userRepository;

    // =========================================================================
    // Métodos Públicos
    // =========================================================================

    /**
     * Busca um usuário existente ou cria um novo a partir das informações do
     * Google.
     * 
     * <p>
     * Este método é chamado após uma autenticação OAuth bem-sucedida.
     * Se o usuário já existe (baseado no Google ID), seus dados são atualizados.
     * Caso contrário, um novo usuário é criado.
     * </p>
     * 
     * @param googleUserInfo Informações retornadas pelo Google
     * @return Usuário existente ou recém-criado
     */
    public User findOrCreateUser(GoogleUserInfo googleUserInfo) {
        logger.info("Buscando/criando usuário para Google ID: {}", googleUserInfo.getId());

        // Busca usuário existente pelo Google ID
        Optional<User> existingUser = userRepository.findByGoogleId(googleUserInfo.getId());

        if (existingUser.isPresent()) {
            User user = existingUser.get();
            logger.info("Usuário existente encontrado: id={}, email={}", user.getId(), user.getEmail());

            // Atualiza dados do Google (podem ter mudado)
            user.updateFromGoogleInfo(googleUserInfo);
            user.recordLogin();

            return userRepository.update(user);

        } else {
            logger.info("Criando novo usuário para: {}", googleUserInfo.getEmail());

            // Cria novo usuário
            User newUser = User.fromGoogleUserInfo(googleUserInfo);
            return userRepository.save(newUser);
        }
    }

    /**
     * Busca um usuário pelo ID interno.
     * 
     * @param id ID do usuário
     * @return Optional contendo o usuário se encontrado
     */
    public Optional<User> findById(Long id) {
        logger.debug("Buscando usuário por ID: {}", id);
        return userRepository.findById(id);
    }

    /**
     * Busca um usuário pelo Google ID.
     * 
     * @param googleId ID do Google
     * @return Optional contendo o usuário se encontrado
     */
    public Optional<User> findByGoogleId(String googleId) {
        logger.debug("Buscando usuário por Google ID: {}", googleId);
        return userRepository.findByGoogleId(googleId);
    }

    /**
     * Busca um usuário pelo email.
     * 
     * @param email Email do usuário
     * @return Optional contendo o usuário se encontrado
     */
    public Optional<User> findByEmail(String email) {
        logger.debug("Buscando usuário por email: {}", email);
        return userRepository.findByEmail(email);
    }

    /**
     * Atualiza os dados de um usuário.
     * 
     * @param user Usuário com dados atualizados
     * @return Usuário atualizado
     */
    public User updateUser(User user) {
        logger.info("Atualizando usuário: id={}", user.getId());
        return userRepository.update(user);
    }

    /**
     * Desativa um usuário (soft delete).
     * 
     * @param userId ID do usuário a desativar
     * @return true se desativado com sucesso
     */
    public boolean deactivateUser(Long userId) {
        logger.info("Desativando usuário: id={}", userId);

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setActive(false);
            userRepository.update(user);
            return true;
        }

        logger.warn("Usuário não encontrado para desativação: id={}", userId);
        return false;
    }

    /**
     * Verifica se um usuário está ativo.
     * 
     * @param userId ID do usuário
     * @return true se o usuário existe e está ativo
     */
    public boolean isUserActive(Long userId) {
        Optional<User> userOpt = userRepository.findById(userId);
        return userOpt.map(User::isActive).orElse(false);
    }

    /**
     * Registra um novo login para o usuário.
     * 
     * @param user Usuário que fez login
     */
    public void recordLogin(User user) {
        logger.debug("Registrando login para usuário: id={}", user.getId());
        user.recordLogin();
        userRepository.update(user);
    }
}
