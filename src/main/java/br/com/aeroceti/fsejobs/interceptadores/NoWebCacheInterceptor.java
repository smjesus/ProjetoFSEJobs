/**
 * Projeto:  FSE Jobs  -  Organizador de Trabalhos no FSE
 * 
 * Gerente:  Sergio Murilo  -  smurilo at GMail
 * Data:     Balneario Camboriu/SC  -  2025
 * Equipe:   Murilo, Victor
 */
package br.com.aeroceti.fsejobs.interceptadores;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Interceptor para o Forcar o Cache OFF no Navegador.
 *
 * @author Sergio Murilo - smurilo at Gmail.com
 * @version 1.0
 */
@Component
public class NoWebCacheInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(
            jakarta.servlet.http.HttpServletRequest request,
            HttpServletResponse response,
            Object handler) {

        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Expires", "0");

        return true;
    }
}
/*                    End of Class                                            */