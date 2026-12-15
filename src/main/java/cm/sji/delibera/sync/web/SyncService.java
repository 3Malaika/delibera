package cm.sji.delibera.sync.web;

import cm.sji.delibera.shared.api.ApiException;
import cm.sji.delibera.sync.domain.SyncCommand;
import cm.sji.delibera.sync.domain.SyncStatus;
import cm.sji.delibera.sync.repo.SyncCommandRepository;
import cm.sji.delibera.academic.domain.Ue;
import cm.sji.delibera.academic.repo.UeRepository;
import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.identity.domain.Assignment;
import cm.sji.delibera.identity.domain.Role;
import cm.sji.delibera.identity.domain.User;
import cm.sji.delibera.identity.repo.AssignmentRepository;
import cm.sji.delibera.identity.repo.RoleRepository;
import cm.sji.delibera.identity.repo.UserRepository;
import cm.sji.delibera.academic.repo.EstablishmentRepository;
import cm.sji.delibera.academic.repo.SemesterRepository;
import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.util.Json;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Idempotent mobile command processing (issues #7 and #9).
 *
 * <p>Two invariants: the client command identifier is the idempotency key, and a
 * base version older than the server version is quarantined instead of being
 * applied silently.</p>
 */
@Service
public class SyncService {

    private final SyncCommandRepository commands;
    private final UeRepository ues;
    private final EstablishmentRepository establishments;
    private final SemesterRepository semesters;
    private final UserRepository users;
    private final RoleRepository roles;
    private final AssignmentRepository assignments;
    private final AuditService auditService;

    public SyncService(
            SyncCommandRepository commands,
            UeRepository ues,
            EstablishmentRepository establishments,
            SemesterRepository semesters,
            UserRepository users,
            RoleRepository roles,
            AssignmentRepository assignments,
            AuditService auditService
    ) {
        this.commands = commands;
        this.ues = ues;
        this.establishments = establishments;
        this.semesters = semesters;
        this.users = users;
        this.roles = roles;
        this.assignments = assignments;
        this.auditService = auditService;
    }

    public record CommandRequest(
            String clientCommandId,
            String clientId,
            String deviceId,
            String entityType,
            String entityId,
            Long baseVersion,
            String establishmentCode,
            UUID sessionId,
            Map<String, Object> payload
    ) {
    }

    public record CommandView(
            UUID id,
            String clientCommandId,
            String status,
            String entityType,
            String entityId,
            Long baseVersion,
            String reason,
            Instant serverTimestamp,
            Instant processedAt,
            boolean replayed
    ) {
    }

    @Transactional
    public CommandView push(CommandRequest request, String scopedEstablishment) {
        if (request.clientCommandId() == null || request.clientCommandId().isBlank()) {
            throw ApiException.badRequest("MISSING_COMMAND_ID",
                    "Identifiant de commande client obligatoire pour garantir l'idempotence.");
        }
        Optional<SyncCommand> existing = commands.findByClientCommandId(request.clientCommandId());
        if (existing.isPresent()) {
            return view(existing.get(), true);
        }
        String entityType = request.entityType() == null ? "" : request.entityType().trim().toUpperCase(Locale.ROOT);
        String establishmentCode = request.establishmentCode() == null
                ? scopedEstablishment : request.establishmentCode();

        SyncCommand command = new SyncCommand();
        command.setClientCommandId(request.clientCommandId());
        command.setClientId(request.clientId());
        command.setDeviceId(request.deviceId());
        command.setUserId(auditService.currentUserId());
        command.setEstablishmentCode(establishmentCode);
        command.setSessionId(request.sessionId());
        command.setEntityType(entityType.isBlank() ? "UNKNOWN" : entityType);
        command.setEntityId(request.entityId());
        command.setBaseVersion(request.baseVersion());
        command.setPayloadJson(request.payload() == null ? null : Json.canonical(request.payload()));
        command.setStatus(SyncStatus.RECEIVED);
        command.setServerTimestamp(Instant.now());
        commands.save(command);

        try {
            switch (entityType) {
                case "UE" -> applyUe(command, request, establishmentCode);
                case "ASSIGNMENT" -> applyAssignment(command, request, establishmentCode);
                default -> reject(command, "Type d'entité non supporté par la synchronisation : " + entityType);
            }
        } catch (ApiException ex) {
            reject(command, ex.getMessage());
        }
        command.setProcessedAt(Instant.now());
        commands.save(command);
        auditService.appendCurrent("SYNC_" + command.getStatus().name(), "SYNC",
                command.getClientCommandId(), null,
                Map.of("entityType", command.getEntityType(), "entityId", String.valueOf(command.getEntityId()),
                        "status", command.getStatus().name()),
                command.getReason(), establishmentCode, request.sessionId());
        return view(command, false);
    }

    @Transactional(readOnly = true)
    public List<CommandView> list(String establishmentCode) {
        return commands.findAllByOrderByServerTimestampDesc().stream()
                .filter(command -> establishmentCode == null
                        || Objects.equals(command.getEstablishmentCode(), establishmentCode))
                .limit(200)
                .map(command -> view(command, false))
                .toList();
    }

    private void applyUe(SyncCommand command, CommandRequest request, String establishmentCode) {
        Ue ue = resolveUe(request.entityId(), establishmentCode);
        Long serverVersion = ue.getVersion();
        if (request.baseVersion() != null && !request.baseVersion().equals(serverVersion)) {
            quarantine(command, "Version serveur " + serverVersion + " différente de la version de base "
                    + request.baseVersion() + " : commande mise en quarantaine.");
            return;
        }
        Map<String, Object> payload = request.payload() == null ? Map.of() : request.payload();
        if (payload.get("label") instanceof String label && !label.isBlank()) {
            ue.setLabel(label.trim());
        }
        if (payload.get("credits") != null) {
            try {
                ue.setCredits(new BigDecimal(String.valueOf(payload.get("credits"))));
            } catch (NumberFormatException ex) {
                throw ApiException.badRequest("INVALID_CREDITS", "Crédits invalides.");
            }
        }
        if (payload.get("level") != null) {
            try {
                ue.setLevel(Integer.parseInt(String.valueOf(payload.get("level"))));
            } catch (NumberFormatException ex) {
                throw ApiException.badRequest("INVALID_LEVEL", "Niveau invalide.");
            }
        }
        if (payload.get("semesterCode") instanceof String semesterCode && !semesterCode.isBlank()) {
            String normalized = semesterCode.trim().toUpperCase(Locale.ROOT);
            boolean known = semesters.findAllByOrderByOrderIndexAsc().stream()
                    .anyMatch(semester -> semester.getCode().equals(normalized));
            if (!known) {
                throw ApiException.badRequest("UNKNOWN_SEMESTER", "Semestre inconnu : " + normalized);
            }
            ue.setSemesterCode(normalized);
        }
        if (payload.get("active") instanceof Boolean active) {
            ue.setActive(active);
        }
        ues.save(ue);
        command.setStatus(SyncStatus.APPLIED);
        command.setResultJson(Json.canonical(Map.of("ueId", ue.getId().toString(),
                "version", String.valueOf(ue.getVersion()))));
    }

    private void applyAssignment(SyncCommand command, CommandRequest request, String establishmentCode) {
        Map<String, Object> payload = request.payload() == null ? Map.of() : request.payload();
        String email = stringValue(payload.get("email"));
        String roleCode = stringValue(payload.get("roleCode")).toUpperCase(Locale.ROOT);
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.badRequest("UNKNOWN_USER", "Compte inconnu : " + email));
        Role role = roles.findByCode(roleCode)
                .orElseThrow(() -> ApiException.badRequest("UNKNOWN_ROLE", "Rôle inconnu : " + roleCode));
        Assignment assignment = new Assignment();
        assignment.setUser(user);
        assignment.setRole(role);
        if (establishmentCode != null && !establishmentCode.isBlank()) {
            assignment.setEstablishment(establishments.findByCode(establishmentCode)
                    .orElseThrow(() -> ApiException.badRequest("UNKNOWN_ESTABLISHMENT",
                            "Établissement inconnu : " + establishmentCode)));
        }
        assignment.setValidFrom(Instant.now());
        assignment.setActive(true);
        assignment.setMotif("Commande mobile " + command.getClientCommandId());
        assignments.save(assignment);
        command.setStatus(SyncStatus.APPLIED);
        command.setResultJson(Json.canonical(Map.of("assignmentId", assignment.getId().toString())));
    }

    private Ue resolveUe(String entityId, String establishmentCode) {
        if (entityId == null || entityId.isBlank()) {
            throw ApiException.badRequest("MISSING_ENTITY", "Identifiant d'UE manquant.");
        }
        try {
            UUID id = UUID.fromString(entityId);
            Ue ue = ues.findById(id).orElseThrow(() -> ApiException.notFound("UE"));
            if (establishmentCode != null && !ue.getEstablishment().getCode().equals(establishmentCode)) {
                throw ApiException.forbidden("CROSS_ESTABLISHMENT",
                        "Accès croisé SJI/SJM refusé et journalisé.");
            }
            return ue;
        } catch (IllegalArgumentException ex) {
            return ues.findByEstablishmentCodeAndCode(establishmentCode, entityId)
                    .orElseThrow(() -> ApiException.notFound("UE " + entityId));
        }
    }

    private void quarantine(SyncCommand command, String reason) {
        command.setStatus(SyncStatus.QUARANTINED);
        command.setReason(reason);
    }

    private void reject(SyncCommand command, String reason) {
        command.setStatus(SyncStatus.REJECTED);
        command.setReason(reason);
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private CommandView view(SyncCommand command, boolean replayed) {
        return new CommandView(
                command.getId(), command.getClientCommandId(), command.getStatus().name(),
                command.getEntityType(), command.getEntityId(), command.getBaseVersion(),
                command.getReason(), command.getServerTimestamp(), command.getProcessedAt(), replayed
        );
    }
}
