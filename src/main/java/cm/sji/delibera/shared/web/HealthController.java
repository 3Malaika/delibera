package cm.sji.delibera.shared.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "Santé", description = "Sonde de disponibilité")
public class HealthController {

    private final String applicationName;

    public HealthController(@Value("${spring.application.name:delibera-api}") String applicationName) {
        this.applicationName = applicationName;
    }

    @GetMapping({"/health", "/api/v1/health"})
    @Operation(summary = "Disponibilité de l'API")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", applicationName);
        body.put("timestamp", Instant.now().toString());
        body.put("version", "0.2.0");
        return body;
    }
}
