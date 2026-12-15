package cm.sji.delibera.identity.web;

import cm.sji.delibera.identity.service.IdentityService;
import cm.sji.delibera.identity.web.IdentityDtos.AssignmentView;
import cm.sji.delibera.identity.web.IdentityDtos.CreateAssignmentRequest;
import cm.sji.delibera.identity.web.IdentityDtos.CreateUserRequest;
import cm.sji.delibera.identity.web.IdentityDtos.DeactivateAssignmentRequest;
import cm.sji.delibera.identity.web.IdentityDtos.PermissionMatrixRow;
import cm.sji.delibera.identity.web.IdentityDtos.PermissionView;
import cm.sji.delibera.identity.web.IdentityDtos.RoleView;
import cm.sji.delibera.identity.web.IdentityDtos.UpdateUserRequest;
import cm.sji.delibera.identity.web.IdentityDtos.UpdateUserStatusRequest;
import cm.sji.delibera.identity.web.IdentityDtos.UserView;
import cm.sji.delibera.shared.api.ApiException;
import cm.sji.delibera.shared.api.PageResponse;
import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.security.Permissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Identité et autorisations", description = "Utilisateurs, rôles, permissions, affectations")
public class IdentityController {

    private final IdentityService identityService;
    private final AuthorizationService authorizationService;

    public IdentityController(IdentityService identityService, AuthorizationService authorizationService) {
        this.identityService = identityService;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/users")
    @Operation(summary = "Lister les comptes individuels")
    public PageResponse<UserView> users(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String establishmentCode
    ) {
        authorizationService.require(Permissions.USER_READ);
            return identityService.listUsers(q, page, Math.min(size, 100),
                    authorizationService.scopedEstablishmentCodes(establishmentCode));
    }

    @PostMapping("/users")
    @Operation(summary = "Créer un compte individuel lié au SSO (ou compte de secours contrôlé)")
    public UserView createUser(@Valid @RequestBody CreateUserRequest request) {
        authorizationService.require(Permissions.USER_WRITE);
        return identityService.createUser(request, null);
    }

    @PatchMapping("/users/{id}")
    @Operation(summary = "Modifier les informations d’un compte")
    public UserView updateUser(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        authorizationService.require(Permissions.USER_WRITE);
        return identityService.updateUser(id, request);
    }

    @PatchMapping("/users/{id}/status")
    @Operation(summary = "Activer ou suspendre un compte")
    public UserView setStatus(@PathVariable UUID id, @Valid @RequestBody UpdateUserStatusRequest request) {
        authorizationService.require(Permissions.USER_WRITE);
        return identityService.setStatus(id, request.status(), request.motif());
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Supprimer un compte en conservant son historique")
    public UserView deleteUser(@PathVariable UUID id) {
        authorizationService.require(Permissions.USER_WRITE);
        return identityService.deleteUser(id);
    }

    @GetMapping("/roles")
    @Operation(summary = "Lister les rôles et leurs permissions")
    public List<RoleView> roles() {
        authorizationService.require(Permissions.ROLE_READ);
        return identityService.listRoles();
    }

    @GetMapping("/permissions")
    @Operation(summary = "Lister les permissions atomiques")
    public List<PermissionView> permissions() {
        authorizationService.require(Permissions.ROLE_READ);
        return identityService.listPermissions();
    }

    @GetMapping("/permission-matrix")
    @Operation(summary = "Matrice rôle → permissions du cahier d’analyse §4.1")
    public List<PermissionMatrixRow> matrix() {
        authorizationService.require(Permissions.ROLE_READ);
        return identityService.permissionMatrix();
    }

    @GetMapping("/assignments")
    @Operation(summary = "Lister les affectations visibles")
    public List<AssignmentView> assignments(
            @RequestParam(required = false) String establishmentCode,
            @RequestParam(required = false) UUID userId
    ) {
        authorizationService.require(Permissions.ASSIGNMENT_READ);
        String scoped = authorizationService.scopedEstablishment(establishmentCode);
        return identityService.listAssignments(scoped, userId);
    }

    @PostMapping("/assignments")
    @Operation(summary = "Affecter un rôle à un utilisateur, pour un établissement et une période")
    public AssignmentView createAssignment(@Valid @RequestBody CreateAssignmentRequest request) {
        authorizationService.require(Permissions.ASSIGNMENT_WRITE);
        if (request.establishmentCode() == null || request.establishmentCode().isBlank()) {
            if (!authorizationService.isGlobal()) {
                throw ApiException.forbidden("GLOBAL_ASSIGNMENT_FORBIDDEN",
                        "Seul un administrateur global peut créer une affectation sans établissement.");
            }
        } else {
            authorizationService.requireEstablishment(Permissions.ASSIGNMENT_WRITE, request.establishmentCode());
        }
        if ("ADMIN".equals(request.roleCode()) && !authorizationService.isGlobal()) {
            throw ApiException.forbidden("ADMIN_ASSIGNMENT_FORBIDDEN",
                    "Le rôle administrateur technique est réservé à un administrateur global.");
        }
        return identityService.createAssignment(request);
    }

    @DeleteMapping("/assignments/{id}")
    @Operation(summary = "Désactiver une affectation sans la supprimer")
    public AssignmentView deactivateAssignment(
            @PathVariable UUID id,
            @RequestBody(required = false) DeactivateAssignmentRequest request
    ) {
        authorizationService.require(Permissions.ASSIGNMENT_WRITE);
        return identityService.deactivateAssignment(id, request == null ? null : request.motif());
    }
}
