package org.example.digitalwallet.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "Digital Wallet API",
        version = "1.0.0",
        description = """
            A comprehensive digital wallet API that provides secure financial transaction management.
            
            Features:
            - Multi-currency wallet management (TRY, USD, EUR)
            - Secure deposit and withdrawal operations
            - Transaction approval workflow for high-value transactions (>1000)
            - Balance management with separate usable and total balances
            - Role-based access control (Customers vs Employees)
            - Comprehensive audit logging and event tracking
            - Redis-based caching for improved performance
            - Transaction idempotency for financial safety
            """,
        contact = @Contact(
            name = "Digital Wallet Team",
            email = "support@digitalwallet.com"
        ),
        license = @License(
            name = "MIT License",
            url = "https://opensource.org/licenses/MIT"
        )
    ),
    servers = {
        @Server(url = "http://localhost:8080", description = "Development server"),
        @Server(url = "https://api.digitalwallet.com", description = "Production server")
    },
    security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "JWT token for authentication. Login with /api/auth/login to get your token."
)
public class OpenApiConfig {

}