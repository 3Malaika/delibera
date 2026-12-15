package cm.sji.delibera.shared.security;

import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.shared.api.ApiException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;

/**
 * Server-side authorization gate. Every controller calls this service before
 * touching a resource; the client is never trusted for a role, an establishment
 * or a permission (issues #1, #2, #6, #7).
 */
@Service
public class AuthorizationService {

    private final AuditService auditService;

    public AuthorizationService(AuditService auditService) {
        this.auditService = auditService;
    }

    public UserPrincipal principal() {
        UserPrincipal principal = AuditService.currentPrincipal();
        if (principal == null) {
            throw ApiException.unauthorized("Authentification requise.");
        }
        return principal;
    }

    public boolean isGlobal() {
        return principal().global();
    }

    public void require(String permission) {
        UserPrincipal principal = principal();
        if (!principal.hasPermission(permission)) {
            auditService.appendAccessDenied(permission, "API", permission, null);
            throw ApiException.forbidden("FORBIDDEN",
                    "Permission requise : " + permission + ".");
        }
    }

    public void requireEstablishment(String permission, String establishmentCode) {
        UserPrincipal principal = principal();
        if (!principal.hasPermission(permission)) {
            auditService.appendAccessDenied(permission, "ESTABLISHMENT", establishmentCode, establishmentCode);
            throw ApiException.forbidden("FORBIDDEN",
                    "Permission requise : " + permission + ".");
        }
        if (establishmentCode != null && !principal.global()
                && !principal.establishmentCodes().contains(establishmentCode)) {
            auditService.appendAccessDenied(permission, "ESTABLISHMENT", establishmentCode, establishmentCode);
            throw ApiException.forbidden("CROSS_ESTABLISHMENT",
                    "Accès croisé SJI/SJM refusé et journalisé.");
        }
    }

    /**
     * Returns the establishment a list query must be restricted to. A scoped
     * user asking for another establishment is refused and audited rather than
     * silently receiving an empty list.
     */
    public String scopedEstablishment(String requestedCode) {
        UserPrincipal principal = principal();
        if (requestedCode != null && !requestedCode.isBlank()) {
            if (!principal.global() && !principal.establishmentCodes().contains(requestedCode)) {
                auditService.appendAccessDenied("REFERENTIAL_READ", "ESTABLISHMENT", requestedCode, requestedCode);
                throw ApiException.forbidden("CROSS_ESTABLISHMENT",
                        "Accès croisé SJI/SJM refusé et journalisé.");
            }
            return requestedCode;
        }
        if (!principal.global() && principal.establishmentCodes().size() == 1) {
            return principal.establishmentCodes().iterator().next();
        }
        return null;
    }

    public Optional<Set<String>> scopedEstablishmentCodes(String requestedCode) {
        UserPrincipal principal = principal();
        if (requestedCode != null && !requestedCode.isBlank()) {
            if (!principal.global() && !principal.establishmentCodes().contains(requestedCode)) {
                auditService.appendAccessDenied("USER_READ", "ESTABLISHMENT", requestedCode, requestedCode);
                throw ApiException.forbidden("CROSS_ESTABLISHMENT",
                        "Accès croisé SJI/SJM refusé et journalisé.");
            }
            return Optional.of(Set.of(requestedCode));
        }
        return principal.global()
                ? Optional.empty()
                : Optional.of(Set.copyOf(principal.establishmentCodes()));
    }

    public void requireAnyEstablishmentAccess(String establishmentCode) {
        UserPrincipal principal = principal();
        if (establishmentCode != null && !principal.global()
                && !principal.establishmentCodes().contains(establishmentCode)) {
            auditService.appendAccessDenied("SCOPE_CHECK", "ESTABLISHMENT", establishmentCode, establishmentCode);
            throw ApiException.forbidden("CROSS_ESTABLISHMENT",
                    "Accès croisé SJI/SJM refusé et journalisé.");
        }
    }
}
