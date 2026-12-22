package br.com.farmaciasaoluis.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * - CORS: só as telas do próprio sistema podem chamar a API (CORS_ORIGIN no .env).
 * - Telas: se o frontend foi gerado (frontend/out), o backend serve as telas no mesmo endereço da API.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final List<String> DEFAULT_ORIGINS = List.of(
        "http://localhost:5173", "http://127.0.0.1:5173", "http://localhost:5174", "http://127.0.0.1:5174");

    private final Environment env;

    public WebConfig(Environment env) {
        this.env = env;
    }

    static Path frontendDir(Environment env) {
        return Path.of(Config.getOr(env, "FRONTEND_DIR", "../frontend/out")).toAbsolutePath().normalize();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String configured = Config.get(env, "CORS_ORIGIN");
        List<String> origins = configured == null ? DEFAULT_ORIGINS
            : Arrays.stream(configured.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        registry.addMapping("/api/**").allowedOrigins(origins.toArray(String[]::new))
            .allowedMethods("GET", "HEAD", "PUT", "PATCH", "POST", "DELETE").allowedHeaders("*");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Cabeçalhos de segurança da API (como o helmet fazia).
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setHeader("X-Frame-Options", "SAMEORIGIN");
                response.setHeader("Referrer-Policy", "no-referrer");
                response.setHeader("Cross-Origin-Resource-Policy", "same-origin");
                return true;
            }
        }).addPathPatterns("/api/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = frontendDir(env);
        // O nome destes arquivos muda junto com o conteúdo: o navegador pode guardar para sempre.
        registry.addResourceHandler("/_next/static/**")
            .addResourceLocations(new FileSystemResource(dir + "/_next/static/"))
            .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
        // As páginas têm sempre o mesmo endereço: o navegador pergunta a cada abertura se mudaram. Sem isto ele decide
        // sozinho por quanto tempo guardar e mostra a versão antiga depois de uma atualização.
        registry.addResourceHandler("/**")
            .addResourceLocations(new FileSystemResource(dir.toString() + "/"))
            .setCacheControl(CacheControl.noCache())
            .resourceChain(false)
            .addResolver(new PathResourceResolver() {
                @Override
                protected Resource getResource(String resourcePath, Resource location) throws IOException {
                    if (resourcePath.startsWith("api/")) return null;
                    // /vendas → vendas.html; / → index.html; endereço desconhecido → 404.html (volta para o PDV)
                    List<String> candidates = new ArrayList<>();
                    String clean = resourcePath.endsWith("/") ? resourcePath.substring(0, resourcePath.length() - 1) : resourcePath;
                    if (clean.isEmpty()) candidates.add("index.html");
                    else {
                        candidates.add(clean);
                        candidates.add(clean + ".html");
                        candidates.add(clean + "/index.html");
                    }
                    for (String candidate : candidates) {
                        Resource resource = super.getResource(candidate, location);
                        if (resource != null && resource.isReadable() && !Files.isDirectory(resource.getFile().toPath())) return resource;
                    }
                    if (clean.contains(".")) return null;
                    Resource notFound = super.getResource("404.html", location);
                    return notFound != null && notFound.isReadable() ? notFound : null;
                }
            });
    }

    /** Endereços /api que não existem, e a página inicial quando o frontend ainda não foi gerado. */
    @Hidden
    @RestController
    static class Fallback {

        private final Environment env;

        Fallback(Environment env) {
            this.env = env;
        }

        @RequestMapping("/api/**")
        public ResponseEntity<MensagemResponse> rotaDaApiNaoEncontrada() {
            return ResponseEntity.status(404).body(new MensagemResponse("Rota não encontrada."));
        }

        @RequestMapping("/")
        public ResponseEntity<?> home() throws IOException {
            Path index = frontendDir(env).resolve("index.html");
            if (Files.isReadable(index)) {
                return ResponseEntity.ok().cacheControl(CacheControl.noCache()).header("Content-Type", "text/html; charset=utf-8").body(Files.readString(index));
            }
            return ResponseEntity.ok(new MensagemResponse("API Farmácia São Luís funcionando."));
        }
    }
}
