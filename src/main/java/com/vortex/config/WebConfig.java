package com.vortex.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.vortex.service.AuditoriaService;
import com.vortex.service.MetricasService;

/** Registra el interceptor de sesion, roles y medicion de tiempos para todas las paginas. */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final MetricasService metricas;
    private final AuditoriaService auditoria;

    public WebConfig(MetricasService metricas, AuditoriaService auditoria) {
        this.metricas = metricas;
        this.auditoria = auditoria;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SesionInterceptor(metricas, auditoria))
                .addPathPatterns("/**")
                .excludePathPatterns("/css/**", "/js/**", "/img/**", "/favicon.ico");
    }
}
