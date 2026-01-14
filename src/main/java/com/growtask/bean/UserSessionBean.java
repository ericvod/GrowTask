package com.growtask.bean;

import java.io.Serializable;

import javax.annotation.PostConstruct;
import javax.enterprise.context.SessionScoped;
import javax.faces.context.ExternalContext;
import javax.faces.context.FacesContext;
import javax.inject.Inject;
import javax.inject.Named;
import javax.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.growtask.model.User;
import com.growtask.service.GoogleOAuthService;
import com.growtask.servlet.OAuthCallbackServlet;

/**
 * Bean de sessão do usuário (Session Scoped).
 * 
 * <p>
 * Este bean mantém as informações do usuário logado durante
 * toda a sessão HTTP. É usado para:
 * </p>
 * 
 * <ul>
 * <li>Armazenar dados do usuário autenticado</li>
 * <li>Verificar se o usuário está logado</li>
 * <li>Acessar informações do perfil nas páginas</li>
 * <li>Realizar logout</li>
 * </ul>
 * 
 * <h3>Uso em XHTML:</h3>
 * 
 * <pre>
 * &lt;h:outputText value="#{userSessionBean.user.name}" /&gt;
 * &lt;h:outputText value="#{userSessionBean.user.email}" /&gt;
 * &lt;h:graphicImage value="#{userSessionBean.user.pictureUrl}" /&gt;
 * 
 * &lt;h:panelGroup rendered="#{userSessionBean.loggedIn}"&gt;
 *     &lt;!-- Conteúdo para usuários logados --&gt;
 * &lt;/h:panelGroup&gt;
 * </pre>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Named
@SessionScoped
public class UserSessionBean implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final Logger logger = LoggerFactory.getLogger(UserSessionBean.class);

    // =========================================================================
    // Campos
    // =========================================================================

    /** Usuário autenticado */
    private User user;

    /** Access token do OAuth */
    private String accessToken;

    @Inject
    private GoogleOAuthService oauthService;

    // =========================================================================
    // Inicialização
    // =========================================================================

    /**
     * Construtor padrão.
     */
    public UserSessionBean() {
    }

    /**
     * Inicialização pós-construção.
     * Recupera o usuário da sessão HTTP se disponível.
     */
    @PostConstruct
    public void init() {
        logger.debug("Inicializando UserSessionBean");
        loadUserFromSession();
    }

    /**
     * Carrega o usuário da sessão HTTP.
     */
    private void loadUserFromSession() {
        try {
            FacesContext facesContext = FacesContext.getCurrentInstance();

            // Se FacesContext não está disponível, tenta novamente depois
            if (facesContext == null) {
                logger.debug("FacesContext não disponível no momento");
                return;
            }

            ExternalContext externalContext = facesContext.getExternalContext();
            HttpSession session = (HttpSession) externalContext.getSession(false);

            if (session != null) {
                User sessionUser = (User) session.getAttribute(OAuthCallbackServlet.SESSION_USER_KEY);
                String sessionToken = (String) session.getAttribute(OAuthCallbackServlet.SESSION_TOKEN_KEY);

                if (sessionUser != null) {
                    this.user = sessionUser;
                    this.accessToken = sessionToken;
                    logger.info("Usuário carregado da sessão: id={}, email={}",
                            user.getId(), user.getEmail());
                } else {
                    logger.debug("Nenhum usuário encontrado na sessão HTTP");
                }
            } else {
                logger.debug("Sessão HTTP não existe");
            }
        } catch (Exception e) {
            logger.warn("Erro ao carregar usuário da sessão: {}", e.getMessage(), e);
        }
    }

    // =========================================================================
    // Métodos Públicos
    // =========================================================================

    /**
     * Verifica se o usuário está logado.
     * 
     * @return true se há um usuário autenticado
     */
    public boolean isLoggedIn() {
        // Sempre tenta recarregar se não houver usuário
        if (user == null) {
            logger.debug("User null, tentando carregar da sessão");
            loadUserFromSession();
        }

        boolean loggedIn = user != null && user.isActive();
        logger.debug("isLoggedIn: {}, userId: {}", loggedIn, getUserId());
        return loggedIn;
    }

    /**
     * Realiza o logout do usuário.
     * 
     * <p>
     * Este método:
     * </p>
     * <ol>
     * <li>Revoga o token de acesso no Google</li>
     * <li>Limpa os dados do bean</li>
     * <li>Invalida a sessão HTTP</li>
     * <li>Redireciona para a página de login</li>
     * </ol>
     * 
     * @return URL de navegação para a página de login
     */
    public String logout() {
        logger.info("Realizando logout do usuário: {}", user != null ? user.getEmail() : "null");

        try {
            // Revoga o token no Google (opcional, mas recomendado)
            if (accessToken != null && oauthService != null) {
                oauthService.revokeToken(accessToken);
            }

            // Invalida a sessão
            ExternalContext externalContext = FacesContext.getCurrentInstance().getExternalContext();
            HttpSession session = (HttpSession) externalContext.getSession(false);

            if (session != null) {
                session.invalidate();
            }

            // Limpa os dados do bean
            this.user = null;
            this.accessToken = null;

            logger.info("Logout realizado com sucesso");

            // Redireciona para login
            return "/login.xhtml?faces-redirect=true";

        } catch (Exception e) {
            logger.error("Erro durante logout: {}", e.getMessage(), e);
            return "/login.xhtml?faces-redirect=true";
        }
    }

    /**
     * Define o usuário após autenticação bem-sucedida.
     * 
     * @param user        Usuário autenticado
     * @param accessToken Token de acesso
     */
    public void setAuthenticatedUser(User user, String accessToken) {
        this.user = user;
        this.accessToken = accessToken;
        logger.info("Usuário autenticado definido: {}", user.getEmail());
    }

    // =========================================================================
    // Métodos de Acesso Conveniente
    // =========================================================================

    /**
     * Retorna o nome de exibição do usuário.
     * 
     * @return Nome para exibição ou string vazia
     */
    public String getDisplayName() {
        if (user == null) {
            loadUserFromSession();
        }
        return user != null ? user.getDisplayName() : "";
    }

    /**
     * Retorna as iniciais do usuário para avatar.
     * 
     * @return Iniciais do nome
     */
    public String getInitials() {
        if (user == null) {
            loadUserFromSession();
        }
        return user != null ? user.getInitials() : "?";
    }

    /**
     * Retorna o email do usuário.
     * 
     * @return Email ou string vazia
     */
    public String getEmail() {
        if (user == null) {
            loadUserFromSession();
        }
        return user != null ? user.getEmail() : "";
    }

    /**
     * Retorna a URL da foto de perfil.
     * 
     * @return URL da foto ou URL de placeholder
     */
    public String getPictureUrl() {
        if (user == null) {
            loadUserFromSession();
        }
        if (user != null && user.getPictureUrl() != null && !user.getPictureUrl().isEmpty()) {
            return user.getPictureUrl();
        }
        // Retorna um placeholder se não houver foto
        return "https://ui-avatars.com/api/?name=" + getInitials() + "&background=random";
    }

    /**
     * Retorna o ID do usuário logado.
     * 
     * @return ID do usuário ou null
     */
    public Long getUserId() {
        // Garante que o usuário está carregado antes de retornar o ID
        if (user == null) {
            loadUserFromSession();
        }

        Long userId = user != null ? user.getId() : null;
        logger.debug("getUserId chamado: {}", userId);
        return userId;
    }

    // =========================================================================
    // Getters e Setters
    // =========================================================================

    /**
     * Retorna o usuário autenticado.
     * 
     * @return Usuário ou null se não logado
     */
    public User getUser() {
        if (user == null) {
            loadUserFromSession();
        }
        return user;
    }

    /**
     * Define o usuário (usado pelo CDI).
     * 
     * @param user Usuário
     */
    public void setUser(User user) {
        this.user = user;
    }

    /**
     * Retorna o token de acesso.
     * 
     * @return Access token ou null
     */
    public String getAccessToken() {
        return accessToken;
    }

    /**
     * Define o token de acesso.
     * 
     * @param accessToken Token
     */
    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }
}
