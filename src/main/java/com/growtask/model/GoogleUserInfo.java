package com.growtask.model;

import java.io.Serializable;

import com.google.gson.annotations.SerializedName;

/**
 * Representa as informações do usuário retornadas pela API do Google.
 * 
 * <p>
 * Esta classe mapeia a resposta JSON do endpoint userinfo do Google OAuth.
 * Os campos correspondem aos dados disponíveis quando os escopos
 * {@code openid}, {@code email} e {@code profile} são solicitados.
 * </p>
 * 
 * <h3>Exemplo de resposta do Google:</h3>
 * 
 * <pre>
 * {
 *   "id": "123456789012345678901",
 *   "email": "usuario@gmail.com",
 *   "verified_email": true,
 *   "name": "Nome Completo",
 *   "given_name": "Nome",
 *   "family_name": "Sobrenome",
 *   "picture": "https://lh3.googleusercontent.com/...",
 *   "locale": "pt-BR"
 * }
 * </pre>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 * @see <a href=
 *      "https://developers.google.com/identity/protocols/oauth2/openid-connect">Google
 *      OpenID Connect</a>
 */
public class GoogleUserInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    // =========================================================================
    // Campos - Mapeados do JSON do Google
    // =========================================================================

    /**
     * ID único do usuário no Google.
     * Este é o identificador principal e nunca muda.
     */
    @SerializedName("id")
    private String id;

    /**
     * Endereço de email do usuário.
     * Disponível quando o escopo "email" é solicitado.
     */
    @SerializedName("email")
    private String email;

    /**
     * Indica se o email foi verificado pelo Google.
     */
    @SerializedName("verified_email")
    private boolean verifiedEmail;

    /**
     * Nome completo do usuário.
     * Disponível quando o escopo "profile" é solicitado.
     */
    @SerializedName("name")
    private String name;

    /**
     * Primeiro nome (nome próprio) do usuário.
     */
    @SerializedName("given_name")
    private String givenName;

    /**
     * Sobrenome (nome de família) do usuário.
     */
    @SerializedName("family_name")
    private String familyName;

    /**
     * URL da foto de perfil do usuário.
     */
    @SerializedName("picture")
    private String picture;

    /**
     * Código de localidade do usuário (ex: "pt-BR").
     */
    @SerializedName("locale")
    private String locale;

    // =========================================================================
    // Construtores
    // =========================================================================

    /**
     * Construtor padrão.
     * Necessário para deserialização JSON.
     */
    public GoogleUserInfo() {
    }

    /**
     * Construtor com campos principais.
     * 
     * @param id    ID do Google
     * @param email Email do usuário
     * @param name  Nome completo
     */
    public GoogleUserInfo(String id, String email, String name) {
        this.id = id;
        this.email = email;
        this.name = name;
    }

    // =========================================================================
    // Getters e Setters
    // =========================================================================

    /**
     * Retorna o ID único do Google.
     * 
     * @return ID do usuário no Google
     */
    public String getId() {
        return id;
    }

    /**
     * Define o ID do usuário.
     * 
     * @param id ID do Google
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Retorna o email do usuário.
     * 
     * @return Email
     */
    public String getEmail() {
        return email;
    }

    /**
     * Define o email do usuário.
     * 
     * @param email Email
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Verifica se o email foi verificado pelo Google.
     * 
     * @return true se o email foi verificado
     */
    public boolean isVerifiedEmail() {
        return verifiedEmail;
    }

    /**
     * Define o status de verificação do email.
     * 
     * @param verifiedEmail Status de verificação
     */
    public void setVerifiedEmail(boolean verifiedEmail) {
        this.verifiedEmail = verifiedEmail;
    }

    /**
     * Retorna o nome completo do usuário.
     * 
     * @return Nome completo
     */
    public String getName() {
        return name;
    }

    /**
     * Define o nome completo do usuário.
     * 
     * @param name Nome completo
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Retorna o primeiro nome do usuário.
     * 
     * @return Primeiro nome
     */
    public String getGivenName() {
        return givenName;
    }

    /**
     * Define o primeiro nome do usuário.
     * 
     * @param givenName Primeiro nome
     */
    public void setGivenName(String givenName) {
        this.givenName = givenName;
    }

    /**
     * Retorna o sobrenome do usuário.
     * 
     * @return Sobrenome
     */
    public String getFamilyName() {
        return familyName;
    }

    /**
     * Define o sobrenome do usuário.
     * 
     * @param familyName Sobrenome
     */
    public void setFamilyName(String familyName) {
        this.familyName = familyName;
    }

    /**
     * Retorna a URL da foto de perfil.
     * 
     * @return URL da foto
     */
    public String getPicture() {
        return picture;
    }

    /**
     * Define a URL da foto de perfil.
     * 
     * @param picture URL da foto
     */
    public void setPicture(String picture) {
        this.picture = picture;
    }

    /**
     * Retorna o código de localidade.
     * 
     * @return Localidade (ex: "pt-BR")
     */
    public String getLocale() {
        return locale;
    }

    /**
     * Define o código de localidade.
     * 
     * @param locale Localidade
     */
    public void setLocale(String locale) {
        this.locale = locale;
    }

    // =========================================================================
    // Métodos auxiliares
    // =========================================================================

    /**
     * Retorna as iniciais do usuário para uso em avatares.
     * 
     * @return Iniciais do nome (ex: "JD" para "John Doe")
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
     * Retorna o primeiro nome ou o email se o nome não estiver disponível.
     * 
     * @return Nome de exibição curto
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
    // Object methods
    // =========================================================================

    @Override
    public String toString() {
        return "GoogleUserInfo{" +
                "id='" + id + '\'' +
                ", email='" + email + '\'' +
                ", name='" + name + '\'' +
                ", verifiedEmail=" + verifiedEmail +
                ", locale='" + locale + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;

        GoogleUserInfo that = (GoogleUserInfo) o;

        return id != null ? id.equals(that.id) : that.id == null;
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}
