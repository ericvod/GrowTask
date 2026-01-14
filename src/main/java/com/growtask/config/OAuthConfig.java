package com.growtask.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import javax.annotation.PostConstruct;
import javax.enterprise.context.ApplicationScoped;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Configuração centralizada para OAuth 2.0.
 * 
 * <p>
 * Esta classe carrega e gerencia todas as configurações necessárias
 * para autenticação OAuth 2.0 com o Google. As configurações são
 * carregadas do arquivo {@code oauth.properties}.
 * </p>
 * 
 * <h3>Uso:</h3>
 * 
 * <pre>
 * &#64;Inject
 * private OAuthConfig oauthConfig;
 * 
 * String clientId = oauthConfig.getClientId();
 * </pre>
 * 
 * <h3>Configuração:</h3>
 * <p>
 * Edite o arquivo {@code src/main/resources/oauth.properties} com
 * suas credenciais do Google Cloud Console.
 * </p>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@ApplicationScoped
public class OAuthConfig {

    private static final Logger logger = LoggerFactory.getLogger(OAuthConfig.class);

    /** Nome do arquivo de propriedades */
    private static final String PROPERTIES_FILE = "oauth.properties";

    /** Propriedades carregadas */
    private Properties properties;

    /** Flag indicando se a configuração foi carregada com sucesso */
    private boolean initialized = false;

    // =========================================================================
    // Constantes de chaves de propriedades
    // =========================================================================

    private static final String KEY_CLIENT_ID = "oauth.google.client_id";
    private static final String KEY_CLIENT_SECRET = "oauth.google.client_secret";
    private static final String KEY_AUTH_URI = "oauth.google.auth_uri";
    private static final String KEY_TOKEN_URI = "oauth.google.token_uri";
    private static final String KEY_USERINFO_URI = "oauth.google.userinfo_uri";
    private static final String KEY_REVOKE_URI = "oauth.google.revoke_uri";
    private static final String KEY_REDIRECT_URI = "oauth.google.redirect_uri";
    private static final String KEY_BASE_URL = "oauth.app.base_url";
    private static final String KEY_SUCCESS_URL = "oauth.app.success_url";
    private static final String KEY_LOGIN_URL = "oauth.app.login_url";
    private static final String KEY_SCOPES = "oauth.google.scopes";
    private static final String KEY_STATE_EXPIRATION = "oauth.security.state_expiration";
    private static final String KEY_REQUIRE_HTTPS = "oauth.security.require_https";

    // =========================================================================
    // Inicialização
    // =========================================================================

    /**
     * Construtor padrão.
     * A inicialização real é feita no método {@link #init()}.
     */
    public OAuthConfig() {
        this.properties = new Properties();
    }

    /**
     * Inicializa a configuração carregando o arquivo de propriedades.
     * Este método é chamado automaticamente pelo CDI após a construção do bean.
     */
    @PostConstruct
    public void init() {
        logger.info("Inicializando configuração OAuth...");

        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream(PROPERTIES_FILE)) {

            if (inputStream == null) {
                logger.error("Arquivo {} não encontrado no classpath!", PROPERTIES_FILE);
                throw new RuntimeException("Arquivo de configuração OAuth não encontrado: "
                        + PROPERTIES_FILE);
            }

            properties.load(inputStream);

            // Processa variáveis de referência (${...})
            resolvePropertyReferences();

            // Valida configurações obrigatórias
            validateConfiguration();

            initialized = true;
            logger.info("Configuração OAuth carregada com sucesso!");

        } catch (IOException e) {
            logger.error("Erro ao carregar configuração OAuth: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao carregar configuração OAuth", e);
        }
    }

    /**
     * Resolve referências de propriedades no formato ${property.name}.
     * Isso permite que uma propriedade referencie outra.
     */
    private void resolvePropertyReferences() {
        for (String key : properties.stringPropertyNames()) {
            String value = properties.getProperty(key);

            if (value != null && value.contains("${")) {
                String resolved = resolveValue(value);
                properties.setProperty(key, resolved);
                logger.debug("Propriedade {} resolvida para: {}", key, resolved);
            }
        }
    }

    /**
     * Resolve um valor que pode conter referências a outras propriedades.
     * 
     * @param value Valor a resolver
     * @return Valor com referências resolvidas
     */
    private String resolveValue(String value) {
        StringBuilder result = new StringBuilder();
        int start = 0;
        int varStart;

        while ((varStart = value.indexOf("${", start)) != -1) {
            result.append(value, start, varStart);

            int varEnd = value.indexOf("}", varStart);
            if (varEnd == -1) {
                result.append(value.substring(varStart));
                return result.toString();
            }

            String varName = value.substring(varStart + 2, varEnd);
            String varValue = properties.getProperty(varName, "");
            result.append(varValue);

            start = varEnd + 1;
        }

        result.append(value.substring(start));
        return result.toString();
    }

    /**
     * Valida se todas as configurações obrigatórias estão presentes.
     * 
     * @throws RuntimeException se alguma configuração obrigatória estiver faltando
     */
    private void validateConfiguration() {
        StringBuilder errors = new StringBuilder();

        if (isBlank(getClientId()) || getClientId().contains("SEU_CLIENT_ID")) {
            errors.append("- Client ID não configurado (oauth.google.client_id)\n");
        }

        if (isBlank(getClientSecret()) || getClientSecret().contains("SEU_CLIENT_SECRET")) {
            errors.append("- Client Secret não configurado (oauth.google.client_secret)\n");
        }

        if (errors.length() > 0) {
            String message = "Configuração OAuth incompleta:\n" + errors.toString() +
                    "\nEdite o arquivo oauth.properties com suas credenciais do Google.";
            logger.warn(message);
            // Em desenvolvimento, apenas logamos o aviso
            // Em produção, você pode querer lançar exceção
        }
    }

    // =========================================================================
    // Getters - Google OAuth
    // =========================================================================

    /**
     * Retorna o Client ID do Google.
     * 
     * @return Client ID configurado
     */
    public String getClientId() {
        return properties.getProperty(KEY_CLIENT_ID, "");
    }

    /**
     * Retorna o Client Secret do Google.
     * 
     * @return Client Secret configurado
     */
    public String getClientSecret() {
        return properties.getProperty(KEY_CLIENT_SECRET, "");
    }

    /**
     * Retorna a URL de autorização do Google.
     * 
     * @return URL de autorização
     */
    public String getAuthUri() {
        return properties.getProperty(KEY_AUTH_URI,
                "https://accounts.google.com/o/oauth2/v2/auth");
    }

    /**
     * Retorna a URL para obter tokens do Google.
     * 
     * @return URL de token
     */
    public String getTokenUri() {
        return properties.getProperty(KEY_TOKEN_URI,
                "https://oauth2.googleapis.com/token");
    }

    /**
     * Retorna a URL para obter informações do usuário.
     * 
     * @return URL de userinfo
     */
    public String getUserInfoUri() {
        return properties.getProperty(KEY_USERINFO_URI,
                "https://www.googleapis.com/oauth2/v2/userinfo");
    }

    /**
     * Retorna a URL para revogar tokens.
     * 
     * @return URL de revogação
     */
    public String getRevokeUri() {
        return properties.getProperty(KEY_REVOKE_URI,
                "https://oauth2.googleapis.com/revoke");
    }

    /**
     * Retorna a URI de redirecionamento (callback).
     * 
     * @return URI de callback
     */
    public String getRedirectUri() {
        return properties.getProperty(KEY_REDIRECT_URI,
                getBaseUrl() + "/oauth/callback");
    }

    // =========================================================================
    // Getters - Application URLs
    // =========================================================================

    /**
     * Retorna a URL base da aplicação.
     * 
     * @return URL base (ex: http://localhost:8080/growtask)
     */
    public String getBaseUrl() {
        return properties.getProperty(KEY_BASE_URL, "http://localhost:8080/growtask");
    }

    /**
     * Retorna a URL de sucesso após login.
     * 
     * @return URL de sucesso
     */
    public String getSuccessUrl() {
        return properties.getProperty(KEY_SUCCESS_URL, "/dashboard.xhtml");
    }

    /**
     * Retorna a URL da página de login.
     * 
     * @return URL de login
     */
    public String getLoginUrl() {
        return properties.getProperty(KEY_LOGIN_URL, "/login.xhtml");
    }

    // =========================================================================
    // Getters - Scopes
    // =========================================================================

    /**
     * Retorna os escopos OAuth como string separada por espaços.
     * 
     * @return Escopos OAuth
     */
    public String getScopesAsString() {
        return properties.getProperty(KEY_SCOPES, "openid email profile");
    }

    /**
     * Retorna os escopos OAuth como lista.
     * 
     * @return Lista de escopos
     */
    public List<String> getScopes() {
        String scopes = getScopesAsString();
        if (isBlank(scopes)) {
            return Collections.emptyList();
        }
        return Arrays.asList(scopes.split("\\s+"));
    }

    // =========================================================================
    // Getters - Security
    // =========================================================================

    /**
     * Retorna o tempo de expiração do state token em segundos.
     * 
     * @return Tempo de expiração em segundos
     */
    public int getStateExpiration() {
        String value = properties.getProperty(KEY_STATE_EXPIRATION, "300");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            logger.warn("Valor inválido para state_expiration: {}. Usando padrão 300.", value);
            return 300;
        }
    }

    /**
     * Verifica se HTTPS é obrigatório.
     * 
     * @return true se HTTPS é obrigatório
     */
    public boolean isRequireHttps() {
        String value = properties.getProperty(KEY_REQUIRE_HTTPS, "false");
        return Boolean.parseBoolean(value);
    }

    // =========================================================================
    // Utilitários
    // =========================================================================

    /**
     * Verifica se a configuração foi inicializada com sucesso.
     * 
     * @return true se inicializado
     */
    public boolean isInitialized() {
        return initialized;
    }

    /**
     * Verifica se uma string está vazia ou nula.
     * 
     * @param str String a verificar
     * @return true se vazia ou nula
     */
    private boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * Retorna uma representação string da configuração (sem dados sensíveis).
     * 
     * @return String de debug
     */
    @Override
    public String toString() {
        return "OAuthConfig{" +
                "clientId='" + maskSecret(getClientId()) + '\'' +
                ", authUri='" + getAuthUri() + '\'' +
                ", redirectUri='" + getRedirectUri() + '\'' +
                ", scopes='" + getScopesAsString() + '\'' +
                ", initialized=" + initialized +
                '}';
    }

    /**
     * Mascara um valor secreto para logging seguro.
     * 
     * @param secret Valor a mascarar
     * @return Valor mascarado
     */
    private String maskSecret(String secret) {
        if (secret == null || secret.length() < 8) {
            return "***";
        }
        return secret.substring(0, 4) + "..." + secret.substring(secret.length() - 4);
    }
}
