package com.growtask.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.PostConstruct;
import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.growtask.config.OAuthConfig;
import com.growtask.model.GoogleUserInfo;

/**
 * Implementação do serviço OAuth 2.0 para autenticação com Google.
 * 
 * <p>
 * Esta classe implementa todo o fluxo OAuth 2.0 Authorization Code Grant
 * para autenticação de usuários via conta Google.
 * </p>
 * 
 * <h3>Fluxo de Autenticação:</h3>
 * 
 * <pre>
 * 1. [Usuário] → Clica em "Login com Google"
 * 2. [App] → Gera state token e redireciona para Google
 * 3. [Google] → Usuário autoriza e Google redireciona de volta com code
 * 4. [App] → Troca code por access_token (server-side)
 * 5. [App] → Usa access_token para obter dados do usuário
 * 6. [App] → Cria sessão e redireciona para dashboard
 * </pre>
 * 
 * <h3>Segurança:</h3>
 * <ul>
 * <li>State token para prevenção de CSRF</li>
 * <li>Troca de tokens feita server-side</li>
 * <li>Tokens armazenados com expiração</li>
 * </ul>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 * @see OAuthService
 * @see OAuthConfig
 */
@Named("googleOAuthService")
@ApplicationScoped
public class GoogleOAuthService implements OAuthService {

    private static final Logger logger = LoggerFactory.getLogger(GoogleOAuthService.class);

    /** Gerador de números aleatórios seguros */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /** Tamanho do state token em bytes */
    private static final int STATE_TOKEN_LENGTH = 32;

    /** Timeout para conexões HTTP (ms) */
    private static final int HTTP_TIMEOUT = 30000;

    /** Cache de state tokens com timestamp de criação */
    private final Map<String, Long> stateTokens = new ConcurrentHashMap<>();

    /** Parser JSON */
    private final Gson gson = new Gson();

    @Inject
    private OAuthConfig oauthConfig;

    // =========================================================================
    // Inicialização
    // =========================================================================

    /**
     * Construtor padrão.
     */
    public GoogleOAuthService() {
    }

    /**
     * Inicialização pós-construção.
     * Limpa tokens expirados periodicamente.
     */
    @PostConstruct
    public void init() {
        logger.info("GoogleOAuthService inicializado");
        cleanExpiredTokens();
    }

    // =========================================================================
    // Implementação OAuthService
    // =========================================================================

    /**
     * {@inheritDoc}
     * 
     * <p>
     * Gera uma URL de autorização do Google OAuth com os seguintes parâmetros:
     * </p>
     * <ul>
     * <li>client_id - ID do aplicativo</li>
     * <li>redirect_uri - URL de callback</li>
     * <li>response_type - "code" para Authorization Code flow</li>
     * <li>scope - Permissões solicitadas</li>
     * <li>state - Token CSRF</li>
     * <li>access_type - "offline" para obter refresh token</li>
     * <li>prompt - "consent" para sempre mostrar tela de consentimento</li>
     * </ul>
     */
    @Override
    public String getAuthorizationUrl(String state) {
        logger.debug("Gerando URL de autorização com state: {}", maskState(state));

        try {
            StringBuilder url = new StringBuilder(oauthConfig.getAuthUri());
            url.append("?client_id=").append(URLEncoder.encode(oauthConfig.getClientId(), "UTF-8"));
            url.append("&redirect_uri=").append(URLEncoder.encode(oauthConfig.getRedirectUri(), "UTF-8"));
            url.append("&response_type=code");
            url.append("&scope=").append(URLEncoder.encode(oauthConfig.getScopesAsString(), "UTF-8"));
            url.append("&state=").append(URLEncoder.encode(state, "UTF-8"));
            url.append("&access_type=offline");
            url.append("&prompt=consent");

            String authUrl = url.toString();
            logger.info("URL de autorização gerada com sucesso");
            logger.debug("URL: {}", authUrl);

            return authUrl;

        } catch (Exception e) {
            logger.error("Erro ao gerar URL de autorização: {}", e.getMessage(), e);
            throw new RuntimeException("Falha ao gerar URL de autorização", e);
        }
    }

    /**
     * {@inheritDoc}
     * 
     * <p>
     * Troca o código de autorização por tokens fazendo uma requisição POST
     * para o token endpoint do Google.
     * </p>
     * 
     * <h4>Requisição:</h4>
     * 
     * <pre>
     * POST https://oauth2.googleapis.com/token
     * Content-Type: application/x-www-form-urlencoded
     * 
     * code=CODE&client_id=ID&client_secret=SECRET&redirect_uri=URI&grant_type=authorization_code
     * </pre>
     * 
     * <h4>Resposta de sucesso:</h4>
     * 
     * <pre>
     * {
     *   "access_token": "ya29...",
     *   "expires_in": 3599,
     *   "refresh_token": "1//...",
     *   "scope": "...",
     *   "token_type": "Bearer",
     *   "id_token": "eyJ..."
     * }
     * </pre>
     */
    @Override
    public String exchangeCodeForTokens(String authorizationCode) throws OAuthException {
        logger.info("Iniciando troca de código por tokens");
        logger.debug("Authorization code (primeiros 10 chars): {}...",
                authorizationCode != null && authorizationCode.length() > 10
                        ? authorizationCode.substring(0, 10)
                        : "null");

        HttpURLConnection connection = null;

        try {
            // Monta os parâmetros do POST
            StringBuilder postData = new StringBuilder();
            postData.append("code=").append(URLEncoder.encode(authorizationCode, "UTF-8"));
            postData.append("&client_id=").append(URLEncoder.encode(oauthConfig.getClientId(), "UTF-8"));
            postData.append("&client_secret=").append(URLEncoder.encode(oauthConfig.getClientSecret(), "UTF-8"));
            postData.append("&redirect_uri=").append(URLEncoder.encode(oauthConfig.getRedirectUri(), "UTF-8"));
            postData.append("&grant_type=authorization_code");

            byte[] postDataBytes = postData.toString().getBytes(StandardCharsets.UTF_8);

            // Configura a conexão
            URL url = new URL(oauthConfig.getTokenUri());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            connection.setRequestProperty("Content-Length", String.valueOf(postDataBytes.length));
            connection.setDoOutput(true);
            connection.setConnectTimeout(HTTP_TIMEOUT);
            connection.setReadTimeout(HTTP_TIMEOUT);

            // Envia a requisição
            try (OutputStream os = connection.getOutputStream()) {
                os.write(postDataBytes);
            }

            // Lê a resposta
            int responseCode = connection.getResponseCode();
            String responseBody = readResponse(connection, responseCode);

            logger.debug("Token endpoint respondeu com código: {}", responseCode);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                // Parse da resposta JSON
                JsonObject jsonResponse = JsonParser.parseString(responseBody).getAsJsonObject();

                String accessToken = jsonResponse.get("access_token").getAsString();
                logger.info("Tokens obtidos com sucesso");

                // Log de informações adicionais (sem dados sensíveis)
                if (jsonResponse.has("expires_in")) {
                    logger.debug("Token expira em {} segundos", jsonResponse.get("expires_in").getAsInt());
                }

                return accessToken;

            } else {
                // Trata erro
                String errorMessage = parseErrorResponse(responseBody);
                logger.error("Erro na troca de tokens: {} - {}", responseCode, errorMessage);
                throw new OAuthException("Falha na autenticação: " + errorMessage, "TOKEN_EXCHANGE_FAILED");
            }

        } catch (OAuthException e) {
            throw e;
        } catch (IOException e) {
            logger.error("Erro de I/O na troca de tokens: {}", e.getMessage(), e);
            throw new OAuthException("Erro de comunicação com o servidor de autenticação", "IO_ERROR", e);
        } catch (Exception e) {
            logger.error("Erro inesperado na troca de tokens: {}", e.getMessage(), e);
            throw new OAuthException("Erro inesperado na autenticação", "UNEXPECTED_ERROR", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * {@inheritDoc}
     * 
     * <p>
     * Obtém informações do usuário chamando o endpoint userinfo do Google.
     * </p>
     * 
     * <h4>Requisição:</h4>
     * 
     * <pre>
     * GET https://www.googleapis.com/oauth2/v2/userinfo
     * Authorization: Bearer ACCESS_TOKEN
     * </pre>
     */
    @Override
    public GoogleUserInfo getUserInfo(String accessToken) throws OAuthException {
        logger.info("Obtendo informações do usuário");

        HttpURLConnection connection = null;

        try {
            URL url = new URL(oauthConfig.getUserInfoUri());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Authorization", "Bearer " + accessToken);
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(HTTP_TIMEOUT);
            connection.setReadTimeout(HTTP_TIMEOUT);

            int responseCode = connection.getResponseCode();
            String responseBody = readResponse(connection, responseCode);

            logger.debug("UserInfo endpoint respondeu com código: {}", responseCode);

            if (responseCode == HttpURLConnection.HTTP_OK) {
                GoogleUserInfo userInfo = gson.fromJson(responseBody, GoogleUserInfo.class);
                logger.info("Informações do usuário obtidas: email={}", userInfo.getEmail());
                return userInfo;

            } else {
                String errorMessage = parseErrorResponse(responseBody);
                logger.error("Erro ao obter informações do usuário: {} - {}", responseCode, errorMessage);
                throw new OAuthException("Falha ao obter informações do usuário: " + errorMessage, "USERINFO_FAILED");
            }

        } catch (OAuthException e) {
            throw e;
        } catch (IOException e) {
            logger.error("Erro de I/O ao obter informações do usuário: {}", e.getMessage(), e);
            throw new OAuthException("Erro de comunicação ao obter dados do usuário", "IO_ERROR", e);
        } catch (Exception e) {
            logger.error("Erro inesperado ao obter informações do usuário: {}", e.getMessage(), e);
            throw new OAuthException("Erro inesperado ao obter dados do usuário", "UNEXPECTED_ERROR", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * {@inheritDoc}
     * 
     * <p>
     * Revoga o token de acesso no servidor do Google.
     * </p>
     * 
     * <h4>Requisição:</h4>
     * 
     * <pre>
     * POST https://oauth2.googleapis.com/revoke?token=ACCESS_TOKEN
     * </pre>
     */
    @Override
    public boolean revokeToken(String accessToken) {
        logger.info("Revogando token de acesso");

        if (accessToken == null || accessToken.isEmpty()) {
            logger.warn("Token vazio, nada a revogar");
            return true;
        }

        HttpURLConnection connection = null;

        try {
            String revokeUrl = oauthConfig.getRevokeUri() + "?token=" +
                    URLEncoder.encode(accessToken, "UTF-8");

            URL url = new URL(revokeUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            connection.setConnectTimeout(HTTP_TIMEOUT);
            connection.setReadTimeout(HTTP_TIMEOUT);

            int responseCode = connection.getResponseCode();

            // Google retorna 200 para sucesso na revogação
            if (responseCode == HttpURLConnection.HTTP_OK) {
                logger.info("Token revogado com sucesso");
                return true;
            } else {
                logger.warn("Falha ao revogar token: código {}", responseCode);
                return false;
            }

        } catch (Exception e) {
            logger.error("Erro ao revogar token: {}", e.getMessage(), e);
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * {@inheritDoc}
     * 
     * <p>
     * Gera um token de estado criptograficamente seguro usando
     * {@link SecureRandom}.
     * O token é armazenado em memória com timestamp para validação posterior.
     * </p>
     */
    @Override
    public String generateStateToken() {
        // Limpa tokens expirados antes de gerar novo
        cleanExpiredTokens();

        // Gera bytes aleatórios
        byte[] bytes = new byte[STATE_TOKEN_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);

        // Codifica em Base64 URL-safe
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        // Armazena com timestamp
        stateTokens.put(state, System.currentTimeMillis());

        logger.debug("State token gerado: {}", maskState(state));
        return state;
    }

    /**
     * {@inheritDoc}
     * 
     * <p>
     * Valida o token de estado verificando:
     * </p>
     * <ul>
     * <li>Se existe no cache</li>
     * <li>Se não expirou</li>
     * </ul>
     * 
     * <p>
     * O token é removido após validação (single-use).
     * </p>
     */
    @Override
    public boolean validateStateToken(String state) {
        if (state == null || state.isEmpty()) {
            logger.warn("State token vazio ou nulo");
            return false;
        }

        Long timestamp = stateTokens.remove(state); // Remove para garantir uso único

        if (timestamp == null) {
            logger.warn("State token não encontrado no cache");
            return false;
        }

        long expirationMs = oauthConfig.getStateExpiration() * 1000L;
        long age = System.currentTimeMillis() - timestamp;

        if (age > expirationMs) {
            logger.warn("State token expirado (idade: {}ms, máximo: {}ms)", age, expirationMs);
            return false;
        }

        logger.debug("State token validado com sucesso");
        return true;
    }

    // =========================================================================
    // Métodos Auxiliares
    // =========================================================================

    /**
     * Lê a resposta de uma conexão HTTP.
     * 
     * @param connection   Conexão HTTP
     * @param responseCode Código de resposta
     * @return Corpo da resposta como string
     * @throws IOException Se houver erro de leitura
     */
    private String readResponse(HttpURLConnection connection, int responseCode) throws IOException {
        BufferedReader reader;

        if (responseCode >= 200 && responseCode < 300) {
            reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
        } else {
            reader = new BufferedReader(new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8));
        }

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();

        return response.toString();
    }

    /**
     * Extrai mensagem de erro de uma resposta JSON.
     * 
     * @param responseBody Corpo da resposta
     * @return Mensagem de erro formatada
     */
    private String parseErrorResponse(String responseBody) {
        try {
            JsonObject json = JsonParser.parseString(responseBody).getAsJsonObject();

            if (json.has("error_description")) {
                return json.get("error_description").getAsString();
            }
            if (json.has("error")) {
                JsonObject error = json.getAsJsonObject("error");
                if (error.has("message")) {
                    return error.get("message").getAsString();
                }
                return json.get("error").getAsString();
            }

            return responseBody;

        } catch (Exception e) {
            return responseBody;
        }
    }

    /**
     * Remove tokens de estado expirados do cache.
     */
    private void cleanExpiredTokens() {
        long expirationMs = oauthConfig.getStateExpiration() * 1000L;
        long now = System.currentTimeMillis();
        int removed = 0;

        for (Map.Entry<String, Long> entry : stateTokens.entrySet()) {
            if (now - entry.getValue() > expirationMs) {
                stateTokens.remove(entry.getKey());
                removed++;
            }
        }

        if (removed > 0) {
            logger.debug("Removidos {} state tokens expirados", removed);
        }
    }

    /**
     * Mascara um state token para logging seguro.
     * 
     * @param state Token a mascarar
     * @return Token mascarado
     */
    private String maskState(String state) {
        if (state == null || state.length() < 8) {
            return "***";
        }
        return state.substring(0, 4) + "..." + state.substring(state.length() - 4);
    }
}
