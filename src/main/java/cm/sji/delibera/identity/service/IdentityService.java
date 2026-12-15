package cm.sji.delibera.identity.service;

import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.academic.repo.EstablishmentRepository;
import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.identity.domain.Assignment;
import cm.sji.delibera.identity.domain.Permission;
import cm.sji.delibera.identity.domain.Role;
import cm.sji.delibera.identity.domain.User;
import cm.sji.delibera.identity.domain.UserStatus;
import cm.sji.delibera.identity.repo.AssignmentRepository;
import cm.sji.delibera.identity.repo.PermissionRepository;
import cm.sji.delibera.identity.repo.RoleRepository;
import cm.sji.delibera.identity.repo.UserRepository;
import cm.sji.delibera.identity.web.IdentityDtos.AssignmentView;
import cm.sji.delibera.identity.web.IdentityDtos.AuthResponse;
import cm.sji.delibera.identity.web.IdentityDtos.CreateAssignmentRequest;
import cm.sji.delibera.identity.web.IdentityDtos.CreateUserRequest;
import cm.sji.delibera.identity.web.IdentityDtos.LoginRequest;
import cm.sji.delibera.identity.web.IdentityDtos.PermissionMatrixRow;
import cm.sji.delibera.identity.web.IdentityDtos.PermissionView;
import cm.sji.delibera.identity.web.IdentityDtos.RoleView;
import cm.sji.delibera.identity.web.IdentityDtos.UpdateUserRequest;
import cm.sji.delibera.identity.web.IdentityDtos.UserView;
import cm.sji.delibera.shared.api.ApiException;
import cm.sji.delibera.shared.api.PageResponse;
import cm.sji.delibera.shared.security.JwtService;
import cm.sji.delibera.shared.security.UserPrincipal;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class IdentityService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final AssignmentRepository assignments;
    private final EstablishmentRepository establishments;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final String demoMfaCode;

    public IdentityService(
            UserRepository users,
            RoleRepository roles,
            PermissionRepository permissions,
            AssignmentRepository assignments,
            EstablishmentRepository establishments,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService,
            @Value("${delibera.demo.mfa-code:246810}") String demoMfaCode
    ) {
        this.users = users;
        this.roles = roles;
        this.permissions = permissions;
        this.assignments = assignments;
        this.establishments = establishments;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.demoMfaCode = demoMfaCode;
    }

    /** Rebuilt from the database on every request; never trusted from the token. */
    @Transactional(readOnly = true)
    public Optional<UserPrincipal> loadPrincipal(UUID userId) {
        return users.findById(userId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .map(user -> {
                    Instant now = Instant.now();
                    List<Assignment> active = assignments.findByUserIdAndActiveTrue(userId).stream()
                            .filter(assignment -> assignment.getValidFrom() == null
                                    || !assignment.getValidFrom().isAfter(now))
                            .filter(assignment -> assignment.getValidTo() == null
                                    || !assignment.getValidTo().isBefore(now))
                            .toList();

                    Set<String> roleCodes = active.stream()
                            .map(assignment -> assignment.getRole().getCode())
                            .collect(Collectors.toCollection(LinkedHashSet::new));
                    Set<String> permissionCodes = active.stream()
                            .flatMap(assignment -> assignment.getRole().getPermissions().stream())
                            .map(Permission::getCode)
                            .collect(Collectors.toCollection(LinkedHashSet::new));
                    Set<String> establishmentCodes = active.stream()
                            .map(Assignment::getEstablishment)
                            .filter(java.util.Objects::nonNull)
                            .map(Establishment::getCode)
                            .collect(Collectors.toCollection(LinkedHashSet::new));
                    boolean global = roleCodes.contains("ADMIN")
                            || active.stream().anyMatch(assignment -> assignment.getEstablishment() == null);

                    return new UserPrincipal(
                            user.getId(),
                            user.getEmail(),
                            user.getDisplayName(),
                            roleCodes,
                            permissionCodes,
                            establishmentCodes,
                            global,
                            user.isMfaEnabled()
                    );
                });
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String ip, String userAgent) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .orElse(null);
        if (user == null || user.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditService.append(new AuditService.AuditEntry(
                    null, request.email(), "ANONYMOUS", "LOGIN_FAILED", "USER", request.email(),
                    null, Map.of("reason", "bad_credentials"), null, null, null, null, null, ip, userAgent));
            throw ApiException.unauthorized("Identifiants invalides.");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            auditService.append(new AuditService.AuditEntry(
                    user.getId(), user.getEmail(), "ANONYMOUS", "LOGIN_FAILED", "USER", user.getId().toString(),
                    null, Map.of("reason", "suspended"), null, null, null, null, null, ip, userAgent));
            throw ApiException.unauthorized("Ce compte est suspendu.");
        }
        if (user.isMfaEnabled() && !demoMfaCode.equals(request.mfaCode())) {
            auditService.append(new AuditService.AuditEntry(
                    user.getId(), user.getEmail(), "ANONYMOUS", "LOGIN_MFA_FAILED", "USER", user.getId().toString(),
                    null, Map.of("reason", "mfa_required"), null, null, null, null, null, ip, userAgent));
            throw ApiException.unauthorized("Code MFA requis ou invalide.");
        }

        user.setLastLoginAt(Instant.now());
        users.save(user);
        String token = jwtService.issue(user.getId(), user.getEmail());
        UserView view = userView(user);
        auditService.append(new AuditService.AuditEntry(
                user.getId(), user.getEmail(), String.join(",", view.roles()),
                "LOGIN_SUCCESS", "USER", user.getId().toString(),
                null, null, null, view.establishmentCode(), null, null, null, ip, userAgent));
        return new AuthResponse(token, view);
    }

    @Transactional(readOnly = true)
    public UserView currentUser(UUID userId) {
        User user = users.findById(userId).orElseThrow(() -> ApiException.notFound("Utilisateur"));
        return userView(user);
    }

    @Transactional(readOnly = true)
    public UserView userView(User user) {
        List<Assignment> active = assignments.findByUserIdAndActiveTrue(user.getId());
        List<String> roleCodes = active.stream().map(a -> a.getRole().getCode()).distinct().toList();
        List<String> permissionCodes = active.stream()
                .flatMap(a -> a.getRole().getPermissions().stream())
                .map(Permission::getCode).distinct().sorted().toList();
        List<String> establishmentCodes = active.stream()
                .map(Assignment::getEstablishment)
                .filter(java.util.Objects::nonNull)
                .map(Establishment::getCode).distinct().toList();
        String primaryRole = roleCodes.stream().sorted(Comparator.comparingInt(this::rolePriority)).findFirst()
                .orElse("STUDENT");
        return new UserView(
                user.getId(), user.getEmail(), user.getDisplayName(), primaryRole, roleCodes, permissionCodes,
                establishmentCodes, establishmentCodes.stream().findFirst().orElse(null),
                user.getStudentMatricule(), user.getStatus().name(), user.isMfaEnabled(), user.getLastLoginAt()
        );
    }

    private int rolePriority(String code) {
        return switch (code) {
            case "ADMIN" -> 0;
            case "ACADEMIC_MANAGER" -> 1;
            case "JURY_PRESIDENT" -> 2;
            case "DIRECTION" -> 3;
            case "AUDITOR" -> 4;
            case "JURY_MEMBER" -> 5;
            default -> 6;
        };
    }

    @Transactional(readOnly = true)
    public PageResponse<UserView> listUsers(
            String query,
            int page,
            int size,
            Optional<Set<String>> establishmentCodes
    ) {
        if (establishmentCodes.isPresent() && establishmentCodes.get().isEmpty()) {
            return PageResponse.of(List.of(), 0, page, size);
        }
        Instant now = Instant.now();
        Specification<User> specification = (root, criteriaQuery, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            filters.add(cb.notEqual(root.get("status"), UserStatus.DELETED));
            if (establishmentCodes.isPresent()) {
                Subquery<UUID> assignedUsers = criteriaQuery.subquery(UUID.class);
                Root<Assignment> assignment = assignedUsers.from(Assignment.class);
                assignedUsers.select(assignment.get("user").get("id"));
                assignedUsers.where(
                        cb.equal(assignment.get("user").get("id"), root.get("id")),
                        cb.isTrue(assignment.get("active")),
                        assignment.get("establishment").get("code").in(establishmentCodes.get()),
                        cb.lessThanOrEqualTo(assignment.get("validFrom"), now),
                        cb.or(
                                cb.isNull(assignment.get("validTo")),
                                cb.greaterThanOrEqualTo(assignment.get("validTo"), now)
                        )
                );
                filters.add(cb.exists(assignedUsers));
            }
            if (query != null && !query.isBlank()) {
                String like = "%" + query.toLowerCase() + "%";
                filters.add(cb.or(
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(root.get("displayName")), like)
                ));
            }
            return cb.and(filters.toArray(new Predicate[0]));
        };
        Page<User> result = users.findAll(specification,
                PageRequest.of(page, size, Sort.by("displayName").ascending()));
        return PageResponse.of(result.getContent().stream().map(this::userView).toList(),
                result.getTotalElements(), page, size);
    }

    @Transactional
    public UserView createUser(CreateUserRequest request, String establishmentCode) {
        if (users.findByEmailIgnoreCase(request.email()).isPresent()) {
            throw ApiException.conflict("EMAIL_EXISTS", "Un compte existe déjà pour cet e-mail.");
        }
        if (request.backupAccount() && (request.backupPassword() == null || request.backupPassword().length() < 12)) {
            throw ApiException.badRequest("WEAK_BACKUP_PASSWORD",
                    "Le compte de secours exige un mot de passe local d’au moins 12 caractères.");
        }
        User user = new User();
        user.setEmail(request.email().trim().toLowerCase());
        user.setDisplayName(request.displayName().trim());
        user.setStudentMatricule(request.studentMatricule() == null || request.studentMatricule().isBlank()
                ? null : request.studentMatricule().trim());
        UserStatus status = request.status() == null ? UserStatus.ACTIVE : UserStatus.valueOf(request.status());
        if (status == UserStatus.DELETED) {
            throw ApiException.badRequest("INVALID_USER_STATUS", "Un compte doit être supprimé via l’action dédiée.");
        }
        user.setStatus(status);
        user.setMfaEnabled(request.mfaEnabled());
        if (request.backupAccount()) {
            user.setPasswordHash(passwordEncoder.encode(request.backupPassword()));
        }
        users.save(user);
        auditService.appendCurrent("USER_CREATED", "USER", user.getId().toString(), null,
                Map.of("email", user.getEmail(), "status", user.getStatus().name()),
                "Création d’un compte individuel", establishmentCode, null);
        return userView(user);
    }

    @Transactional
    public UserView updateUser(UUID userId, UpdateUserRequest request) {
        User user = users.findById(userId)
                .filter(existing -> existing.getStatus() != UserStatus.DELETED)
                .orElseThrow(() -> ApiException.notFound("Utilisateur"));
        String email = request.email().trim().toLowerCase();
        users.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(userId))
                .ifPresent(existing -> {
                    throw ApiException.conflict("EMAIL_EXISTS", "Un compte existe déjà pour cet e-mail.");
                });

        Map<String, Object> before = Map.of(
                "email", user.getEmail(),
                "displayName", user.getDisplayName(),
                "mfaEnabled", user.isMfaEnabled()
        );
        user.setEmail(email);
        user.setDisplayName(request.displayName().trim());
        user.setStudentMatricule(request.studentMatricule() == null || request.studentMatricule().isBlank()
                ? null : request.studentMatricule().trim());
        user.setMfaEnabled(request.mfaEnabled());
        users.save(user);
        auditService.appendCurrent("USER_UPDATED", "USER", user.getId().toString(), before,
                Map.of("email", user.getEmail(), "displayName", user.getDisplayName(),
                        "mfaEnabled", user.isMfaEnabled()),
                "Modification d’un compte individuel", null, null);
        return userView(user);
    }

    @Transactional
    public UserView setStatus(UUID userId, String status, String motif) {
        User user = users.findById(userId)
                .filter(existing -> existing.getStatus() != UserStatus.DELETED)
                .orElseThrow(() -> ApiException.notFound("Utilisateur"));
        UserStatus target = UserStatus.valueOf(status);
        if (target == UserStatus.DELETED) {
            throw ApiException.badRequest("INVALID_USER_STATUS", "Un compte doit être supprimé via l’action dédiée.");
        }
        UserStatus before = user.getStatus();
        user.setStatus(target);
        users.save(user);
        auditService.appendCurrent("USER_STATUS_CHANGED", "USER", user.getId().toString(),
                Map.of("status", before.name()), Map.of("status", target.name()), motif, null, null);
        return userView(user);
    }

    @Transactional
    public UserView deleteUser(UUID userId) {
        User user = users.findById(userId)
                .filter(existing -> existing.getStatus() != UserStatus.DELETED)
                .orElseThrow(() -> ApiException.notFound("Utilisateur"));
        List<Assignment> activeAssignments = assignments.findByUserIdAndActiveTrue(userId);
        activeAssignments.forEach(assignment -> assignment.setActive(false));
        assignments.saveAll(activeAssignments);

        UserStatus before = user.getStatus();
        user.setStatus(UserStatus.DELETED);
        users.save(user);
        auditService.appendCurrent("USER_DELETED", "USER", user.getId().toString(),
                Map.of("email", user.getEmail(), "status", before.name()),
                Map.of("status", UserStatus.DELETED.name()),
                "Suppression du compte ; affectations historiques conservées", null, null);
        return userView(user);
    }

    @Transactional(readOnly = true)
    public List<RoleView> listRoles() {
        return roles.findAll(Sort.by("code")).stream().map(role -> new RoleView(
                role.getId(), role.getCode(), role.getLabel(), role.getDescription(), role.isSystemRole(),
                role.getPermissions().stream()
                        .sorted(Comparator.comparing(Permission::getCode))
                        .map(p -> new PermissionView(p.getId(), p.getCode(), p.getLabel(), p.getCategory(), p.getDescription()))
                        .toList()
        )).toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionView> listPermissions() {
        return permissions.findAll(Sort.by("category", "code")).stream()
                .map(p -> new PermissionView(p.getId(), p.getCode(), p.getLabel(), p.getCategory(), p.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionMatrixRow> permissionMatrix() {
        return roles.findAll(Sort.by("code")).stream()
                .map(role -> new PermissionMatrixRow(role.getCode(), role.getLabel(),
                        role.getPermissions().stream().map(Permission::getCode).sorted().toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentView> listAssignments(String establishmentCode, UUID userId) {
        List<Assignment> result;
        if (userId != null) {
            result = assignments.findByUserIdOrderByCreatedAtDesc(userId);
        } else {
            result = assignments.findActive(establishmentCode);
        }
        return result.stream().map(this::toAssignmentView).toList();
    }

    @Transactional
    public AssignmentView createAssignment(CreateAssignmentRequest request) {
        User user = users.findById(request.userId()).orElseThrow(() -> ApiException.notFound("Utilisateur"));
        Role role = roles.findByCode(request.roleCode())
                .orElseThrow(() -> ApiException.notFound("Rôle " + request.roleCode()));
        if ("STUDENT".equals(role.getCode())
                && (user.getStudentMatricule() == null || user.getStudentMatricule().isBlank())) {
            throw ApiException.badRequest("STUDENT_MATRICULE_REQUIRED",
                    "Un matricule est requis avant d’affecter le rôle étudiant.");
        }
        Establishment establishment = null;
        if (request.establishmentCode() != null && !request.establishmentCode().isBlank()) {
            establishment = establishments.findByCode(request.establishmentCode())
                    .orElseThrow(() -> ApiException.notFound("Établissement " + request.establishmentCode()));
        }
        String targetEstablishmentCode = establishment == null ? null : establishment.getCode();
        boolean duplicate = assignments.findByUserIdAndActiveTrue(user.getId()).stream().anyMatch(existing ->
                existing.getRole().getCode().equals(role.getCode())
                        && java.util.Objects.equals(
                        existing.getEstablishment() == null ? null : existing.getEstablishment().getCode(),
                        targetEstablishmentCode)
                        && java.util.Objects.equals(existing.getSessionId(), request.sessionId()));
        if (duplicate) {
            throw ApiException.conflict("ASSIGNMENT_EXISTS", "Cette affectation est déjà active.");
        }

        Assignment assignment = new Assignment();
        assignment.setUser(user);
        assignment.setRole(role);
        assignment.setEstablishment(establishment);
        assignment.setSessionId(request.sessionId());
        assignment.setValidFrom(request.validFrom() == null ? Instant.now() : request.validFrom());
        assignment.setValidTo(request.validTo());
        assignment.setMotif(request.motif());
        assignment.setActive(true);
        assignments.save(assignment);
        auditService.appendCurrent("ASSIGNMENT_CREATED", "ASSIGNMENT", assignment.getId().toString(), null,
                Map.of("user", user.getEmail(), "role", role.getCode(),
                        "establishment", establishment == null ? "GLOBAL" : establishment.getCode()),
                request.motif(), establishment == null ? null : establishment.getCode(), request.sessionId());
        return toAssignmentView(assignment);
    }

    @Transactional
    public AssignmentView deactivateAssignment(UUID assignmentId, String motif) {
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> ApiException.notFound("Affectation"));
        assignment.setActive(false);
        assignment.setMotif(motif);
        assignments.save(assignment);
        auditService.appendCurrent("ASSIGNMENT_DEACTIVATED", "ASSIGNMENT", assignment.getId().toString(),
                Map.of("active", true), Map.of("active", false), motif,
                assignment.getEstablishment() == null ? null : assignment.getEstablishment().getCode(),
                assignment.getSessionId());
        return toAssignmentView(assignment);
    }

    private AssignmentView toAssignmentView(Assignment assignment) {
        return new AssignmentView(
                assignment.getId(),
                assignment.getUser().getId(),
                assignment.getUser().getEmail(),
                assignment.getUser().getDisplayName(),
                assignment.getRole().getCode(),
                assignment.getRole().getLabel(),
                assignment.getEstablishment() == null ? null : assignment.getEstablishment().getCode(),
                assignment.getSessionId(),
                assignment.getValidFrom(),
                assignment.getValidTo(),
                assignment.isActive(),
                assignment.getMotif()
        );
    }

    @Transactional(readOnly = true)
    public List<String> establishmentCodesFor(User user) {
        return assignments.findByUserIdAndActiveTrue(user.getId()).stream()
                .map(Assignment::getEstablishment)
                .filter(java.util.Objects::nonNull)
                .map(Establishment::getCode)
                .distinct()
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserView> allUsers() {
        return users.findAll(Sort.by("displayName")).stream().map(this::userView).toList();
    }

    private static final List<String> EMPTY = List.of();

    public List<String> empty() {
        return EMPTY;
    }
}
