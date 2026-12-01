/**
 * Projeto:  CachaBot  -  BOT para o Discord para gerenciar Usuarios.
 * Gerente:  Sergio Murilo  -  smurilo at GMail
 * Data:     Manaus/AM  -  2026
 * Equipe:   Murilo, Victor, Allan
 */
package br.com.aeroceti.fsejobs.configuracoes;

import org.slf4j.Logger;
import jakarta.servlet.*;
import java.io.IOException;
import org.slf4j.LoggerFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

/**
 * Esta FILTRO intercepta Requisicoes Invalidas.
 * Com esse filtro obtemos no log da aplicacao o IP que tentou enviar um Request invalido para analises futuras.
 * 
 * @author Sergio Murilo - smurilo at Gmail.com
 * @version 1.0
 */
@Configuration
public class EarlyMultipartFilterConfig {

    @Value("${application.showIRLL}")
    private boolean mostrarLongLog;
    
    @Bean
    public FilterRegistrationBean<Filter> multipartProbeFilter() {

        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();

        registration.setFilter(new Filter() {

            private final Logger logger = LoggerFactory.getLogger("MultipartProbeFilter");

            @Override
            public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {

                HttpServletRequest request = (HttpServletRequest) req;
                HttpServletResponse response = (HttpServletResponse) res;
                String ct = request.getContentType();

                if (ct != null && ct.toLowerCase().startsWith("multipart/")) {
                    if(mostrarLongLog) {
                        logger.warn("""
                                ===== MULTIPART DETECTADO =====
                                IP          : {}
                                Metodo      : {}
                                URI         : {}
                                Query       : {}
                                ContentType : {}
                                ContentLen  : {}
                                UserAgent   : {}
                                Referer     : {}
                                ================================
                                """,
                                getClientIp(request),
                                request.getMethod(),
                                request.getRequestURI(),
                                request.getQueryString(),
                                ct,
                                request.getContentLengthLong(),
                                request.getHeader("User-Agent"),
                                request.getHeader("Referer")
                        );
                    } else {
                        logger.warn("=== MULTIPART DETECTADO do IP {} ===", getClientIp(request));
                    }
                    response.sendError(400);
                    return;
                }
                chain.doFilter(req, res);
            }

            private String getClientIp(HttpServletRequest request) {
                String xf = request.getHeader("X-Forwarded-For");
                if (xf != null && !xf.isBlank()) {
                    return xf.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        });

        registration.setOrder(Integer.MIN_VALUE);
        return registration;
    }

}
/*                    End of Class                                            */