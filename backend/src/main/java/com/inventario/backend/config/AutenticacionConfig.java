package com.inventario.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Autenticación sencilla basada en sesión. Las claves se convierten a PBKDF2
 * al iniciar el backend; nunca se guardan en texto plano en la sesión.
 */
@Configuration
public class AutenticacionConfig implements WebMvcConfigurer {

    private final byte[] salt = new byte[16];
    private final byte[] cajaHash;
    private final byte[] adminHash;

    public AutenticacionConfig(
            @Value("${app.auth.caja-password}") String cajaPassword,
            @Value("${app.auth.admin-password}") String adminPassword) {
        if (cajaPassword.isBlank() || adminPassword.isBlank()) throw new IllegalArgumentException("Configura ambas claves de acceso.");
        new SecureRandom().nextBytes(salt);
        this.cajaHash = hash(cajaPassword);
        this.adminHash = hash(adminPassword);
    }

    public boolean autenticar(String usuario, String clave) {
        if (usuario == null || clave == null) return false;
        String normalizado = usuario.trim().toUpperCase();
        byte[] recibido = hash(clave);
        if ("CAJA".equals(normalizado)) return MessageDigest.isEqual(cajaHash, recibido);
        if ("ADMIN".equals(normalizado)) return MessageDigest.isEqual(adminHash, recibido);
        return false;
    }

    private byte[] hash(String clave) {
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), salt, 120_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo inicializar la autenticación.", e);
        } finally {
            spec.clearPassword();
        }
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SesionInterceptor())
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    private static class SesionInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
                throws Exception {
            if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

            HttpSession session = request.getSession(false);
            String usuario = session == null ? null : (String) session.getAttribute("usuario");
            String rol = session == null ? null : (String) session.getAttribute("rol");

            if (usuario == null || rol == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"mensaje\":\"Tu sesión terminó. Inicia sesión nuevamente.\"}");
                return false;
            }

            if ("ADMIN".equals(rol)) return true;

            String path = request.getRequestURI().substring(request.getContextPath().length());
            String method = request.getMethod();
            boolean escrituraCatalogo =
                    (path.startsWith("/api/productos") && !("GET".equals(method) || ("PUT".equals(method) && path.matches("/api/productos/[0-9]+")))) ||
                    path.startsWith("/api/recetas") ||
                    path.startsWith("/api/alias") ||
                    path.startsWith("/api/pendientes") ||
                    (path.startsWith("/api/documentos/") && "DELETE".equals(method));

            if (escrituraCatalogo) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"mensaje\":\"Esta acción solo está permitida para ADMIN.\"}");
                return false;
            }
            return true;
        }
    }
}
