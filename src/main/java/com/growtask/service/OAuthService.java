package com.growtask.service;

import com.growtask.model.GoogleUserInfo;

/**
 * Interface para serviços de autenticação OAuth 2.0.
 * 
 * <p>
 * Esta interface define o contrato para implementações de
 * autenticação OAuth com diferentes provedores (Google, Facebook, etc.).
 * </p>
 * 
 * <h3>Fluxo OAuth 2.0:</h3>
 * <ol>
 * <li>{@link #getAuthorizationUrl(String)} - Gera URL de autorização</li>
 * <li>Usuário autoriza na página do provedor</li>
 * <li>{@link #exchangeCodeForTokens(String)} - Troca código por tokens</li>
 * <li>{@link #getUserInfo(String)} - Obtém dados do usuário</li>
 * </ol>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
public interface OAuthService {

    /**
     * Gera a URL de autorização para redirecionar o usuário.
     * 
     * @param state Token de estado para prevenção de CSRF
     * @return URL completa para autorização
     */
    String getAuthorizationUrl(String state);

    /**
     * Troca o código de autorização por tokens de acesso.
     * 
     * @param authorizationCode Código recebido do provedor
     * @return Access token para chamar APIs
     * @throws OAuthException Se houver erro na troca
     */
    String exchangeCodeForTokens(String authorizationCode) throws OAuthException;

    /**
     * Obtém as informações do usuário usando o access token.
     * 
     * @param accessToken Token de acesso válido
     * @return Informações do usuário
     * @throws OAuthException Se houver erro na obtenção
     */
    GoogleUserInfo getUserInfo(String accessToken) throws OAuthException;

    /**
     * Revoga o token de acesso (logout do provedor).
     * 
     * @param accessToken Token a revogar
     * @return true se revogado com sucesso
     */
    boolean revokeToken(String accessToken);

    /**
     * Gera um token de estado seguro para proteção CSRF.
     * 
     * @return Token de estado aleatório
     */
    String generateStateToken();

    /**
     * Valida se um token de estado é válido e não expirou.
     * 
     * @param state Token a validar
     * @return true se válido
     */
    boolean validateStateToken(String state);

    /**
     * Exceção específica para erros OAuth.
     */
    class OAuthException extends Exception {
        private static final long serialVersionUID = 1L;

        private final String errorCode;

        public OAuthException(String message) {
            super(message);
            this.errorCode = "UNKNOWN";
        }

        public OAuthException(String message, String errorCode) {
            super(message);
            this.errorCode = errorCode;
        }

        public OAuthException(String message, Throwable cause) {
            super(message, cause);
            this.errorCode = "UNKNOWN";
        }

        public OAuthException(String message, String errorCode, Throwable cause) {
            super(message, cause);
            this.errorCode = errorCode;
        }

        public String getErrorCode() {
            return errorCode;
        }
    }
}
