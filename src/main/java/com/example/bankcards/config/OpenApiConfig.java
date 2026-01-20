package com.example.bankcards.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Bank REST Test Assignment",
                version = "1.0.0",
                description = """
                        API specification for a bank cards web service.
                        
                        Features:
                        - Bank cards CRUD with filters & pagination
                        - Card operations (activating, blocking, transfers)
                        - JWT authorization with access & refresh tokens
                        """
        ),
        servers = {
                @Server(url = "https://localhost:8443")
        },
        tags = {
                @Tag(name = "Authentication", description = "Registration, authentication & identification"),
                @Tag(name = "Cards", description = "Card operations"),
                @Tag(name = "Users", description = "User operations"),
                @Tag(name = "Block requests", description = "Block request operations")
        }
)
public class OpenApiConfig {
}
