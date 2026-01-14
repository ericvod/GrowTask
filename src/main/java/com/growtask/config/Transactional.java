package com.growtask.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.interceptor.InterceptorBinding;

/**
 * Anotação para marcar métodos que devem ser executados em uma transação.
 * 
 * <p>
 * Use esta anotação em métodos de repositório ou serviço que precisam
 * de transação de banco de dados.
 * </p>
 * 
 * <h3>Exemplo de Uso:</h3>
 * 
 * <pre>
 * {@code @Transactional}
 * public User save(User user) {
 *     entityManager.persist(user);
 *     return user;
 * }
 * </pre>
 * 
 * @author ericvod
 * @version 1.0
 * @since 2026-01-13
 */
@Inherited
@InterceptorBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.TYPE })
public @interface Transactional {
}
