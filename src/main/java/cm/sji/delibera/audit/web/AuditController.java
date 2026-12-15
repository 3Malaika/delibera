package cm.sji.delibera.audit.web;

import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.audit.service.AuditService.AuditView;
import cm.sji.delibera.shared.api.ApiException;
import cm.sji.delibera.shared.api.PageResponse;
import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.security.Permissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Journal d'audit", description = "Journal append-only, chaîné par empreinte SHA-256")
public class AuditController {

    private final AuditService auditService;
    private final AuthorizationService authorizationService;

    public AuditController(AuditService auditService, AuthorizationService authorizationService) {
        this.auditService = auditService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "Consulter le journal d'audit, filtré et paginé")
    public PageResponse<AuditView> list(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String objectType,
            @RequestParam(required = false) String establishmentCode,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        authorizationService.require(Permissions.AUDIT_READ);
        String scoped = authorizationService.scopedEstablishment(establishmentCode);
        return auditService.list(action, actor, objectType, scoped,
                parseInstant(from), parseInstant(to), page, Math.min(size, 100));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un événement et sa chaîne")
    public AuditView get(@PathVariable UUID id) {
        authorizationService.require(Permissions.AUDIT_READ);
        AuditView view = auditService.get(id);
        if (view == null) {
            throw ApiException.notFound("Événement d'audit");
        }
        authorizationService.requireEstablishment(Permissions.AUDIT_READ, view.establishmentCode());
        return view;
    }

    private Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ex) {
            throw ApiException.badRequest("INVALID_DATE", "Date ISO-8601 attendue : " + value);
        }
    }
}
