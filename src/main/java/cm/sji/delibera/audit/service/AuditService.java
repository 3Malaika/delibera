package cm.sji.delibera.audit.service;

import cm.sji.delibera.audit.domain.AuditEvent;
import cm.sji.delibera.audit.repo.AuditEventRepository;
import cm.sji.delibera.shared.api.PageResponse;
import cm.sji.delibera.shared.security.UserPrincipal;
import cm.sji.delibera.shared.util.Json;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Append-only, hash-chained audit journal (issues #6 and #10).
 *
 * Every write commits to the previous event hash. There is deliberately no
 * update or delete method in this service or in the repository contract used by
 * the application; the production migration additionally denies UPDATE/DELETE
 * at the database level.
 */
@Service
public class AuditService {

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    public record AuditEntry(
            UUID actorId,
            String actorEmail,
            String actorRole,
            String action,
            String objectType,
            String objectId,
            Object before,
            Object after,
            String motif,
            String establishmentCode,
            UUID sessionId,
            String correlationId,
            String device,
            String ip,
            String userAgent
    ) {
        public static AuditEntry of(String action, String objectType, Object objectId) {
            return new AuditEntry(null, "system", "SYSTEM", action, objectType, String.valueOf(objectId),
                    null, null, null, null, null, null, null, null, null);
        }
    }

    public record AuditView(
            UUID id,
            Instant createdAt,
            UUID actorId,
            String actorEmail,
            String actorRole,
            String action,
            String objectType,
            String objectId,
            String beforeJson,
            String afterJson,
            String motif,
            String establishmentCode,
            UUID sessionId,
            String correlationId,
            String device,
            String ip,
            String userAgent,
            String prevHash,
            String hash
    ) {
    }

    /**
     * Serialised on the service instance to keep the chain linear in a single
     * node deployment. A clustered deployment must additionally take a row
     * lock; that is documented in the architecture decision record.
     */
    @Transactional
    public synchronized AuditEvent append(AuditEntry entry) {
        Instant now = Instant.now();
        String previousHash = repository.findTopByOrderByCreatedAtDescIdDesc()
                .map(AuditEvent::getHash)
                .orElse(null);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("actorId", entry.actorId() == null ? null : entry.actorId().toString());
        payload.put("actorEmail", entry.actorEmail());
        payload.put("actorRole", entry.actorRole());
        payload.put("action", entry.action());
        payload.put("objectType", entry.objectType());
        payload.put("objectId", entry.objectId());
        payload.put("beforeJson", entry.before() == null ? null : Json.canonical(entry.before()));
        payload.put("afterJson", entry.after() == null ? null : Json.canonical(entry.after()));
        payload.put("motif", entry.motif());
        payload.put("establishmentCode", entry.establishmentCode());
        payload.put("sessionId", entry.sessionId() == null ? null : entry.sessionId().toString());
        payload.put("correlationId", entry.correlationId());
        payload.put("device", entry.device());
        payload.put("ip", entry.ip());
        payload.put("userAgent", entry.userAgent());
        payload.put("createdAt", now.toString());

        String hash = Json.sha256((previousHash == null ? "GENESIS" : previousHash) + "|" + Json.canonical(payload));

        AuditEvent event = new AuditEvent();
        event.setActorId(entry.actorId());
        event.setActorEmail(entry.actorEmail());
        event.setActorRole(entry.actorRole());
        event.setAction(entry.action());
        event.setObjectType(entry.objectType());
        event.setObjectId(entry.objectId());
        event.setBeforeJson((String) payload.get("beforeJson"));
        event.setAfterJson((String) payload.get("afterJson"));
        event.setMotif(entry.motif());
        event.setEstablishmentCode(entry.establishmentCode());
        event.setSessionId(entry.sessionId());
        event.setCorrelationId(entry.correlationId());
        event.setDevice(entry.device());
        event.setIp(entry.ip());
        event.setUserAgent(entry.userAgent());
        event.setPrevHash(previousHash);
        event.setHash(hash);
        event.setCreatedAt(now);
        event.setUpdatedAt(now);
        return repository.save(event);
    }

    public AuditEvent appendCurrent(String action, String objectType, String objectId, Object before, Object after,
                                    String motif, String establishmentCode, UUID sessionId) {
        UserPrincipal principal = currentPrincipal();
        if (principal == null) {
            return append(AuditEntry.of(action, objectType, objectId));
        }
        return append(new AuditEntry(
                principal.userId(),
                principal.email(),
                String.join(",", principal.roles()),
                action,
                objectType,
                objectId,
                before,
                after,
                motif,
                establishmentCode,
                sessionId,
                null,
                null,
                null,
                null
        ));
    }

    public AuditEvent appendAccessDenied(String permission, String objectType, String objectId,
                                         String establishmentCode) {
        UserPrincipal principal = currentPrincipal();
        String actorEmail = principal == null ? "anonymous" : principal.email();
        String actorRole = principal == null ? "ANONYMOUS" : String.join(",", principal.roles());
        return append(new AuditEntry(
                principal == null ? null : principal.userId(),
                actorEmail,
                actorRole,
                "ACCESS_DENIED",
                objectType,
                objectId,
                null,
                Map.of("requiredPermission", permission),
                "Accès refusé par le contrôle serveur",
                establishmentCode,
                null,
                null,
                null,
                null,
                null
        ));
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditView> list(String action, String actor, String objectType, String establishmentCode,
                                        Instant from, Instant to, int page, int size) {
        Specification<AuditEvent> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (action != null && !action.isBlank()) {
                predicates.add(cb.equal(root.get("action"), action));
            }
            if (actor != null && !actor.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("actorEmail")), "%" + actor.toLowerCase() + "%"));
            }
            if (objectType != null && !objectType.isBlank()) {
                predicates.add(cb.equal(root.get("objectType"), objectType));
            }
            if (establishmentCode != null && !establishmentCode.isBlank()) {
                predicates.add(cb.equal(root.get("establishmentCode"), establishmentCode));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Page<AuditEvent> result = repository.findAll(specification,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        return PageResponse.of(result.getContent().stream().map(this::toView).toList(),
                result.getTotalElements(), page, size);
    }

    @Transactional(readOnly = true)
    public AuditView get(UUID id) {
        return repository.findById(id).map(this::toView).orElse(null);
    }

    public AuditView toView(AuditEvent event) {
        return new AuditView(
                event.getId(), event.getCreatedAt(), event.getActorId(), event.getActorEmail(),
                event.getActorRole(), event.getAction(), event.getObjectType(), event.getObjectId(),
                event.getBeforeJson(), event.getAfterJson(), event.getMotif(),
                event.getEstablishmentCode(), event.getSessionId(), event.getCorrelationId(),
                event.getDevice(), event.getIp(), event.getUserAgent(), event.getPrevHash(), event.getHash()
        );
    }

    public UUID currentUserId() {
        UserPrincipal principal = currentPrincipal();
        return principal == null ? null : principal.userId();
    }

    public static UserPrincipal currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        return null;
    }
}
