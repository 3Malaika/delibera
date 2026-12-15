package cm.sji.delibera.identity.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class IdentityDtos {

    private IdentityDtos() {
    }

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password,
            String mfaCode
    ) {
    }

    public record UserView(
            UUID id,
            String email,
            String name,
            String role,
            List<String> roles,
            List<String> permissions,
            List<String> establishments,
            String establishmentCode,
            String studentMatricule,
            String status,
            boolean mfaEnabled,
            Instant lastLoginAt
    ) {
    }

    public record AuthResponse(String token, UserView user) {
    }

    public record CreateUserRequest(
            @Email @NotBlank String email,
            @NotBlank String displayName,
            String studentMatricule,
            String status,
            boolean mfaEnabled,
            boolean backupAccount,
            String backupPassword
    ) {
    }

    public record UpdateUserRequest(
            @Email @NotBlank String email,
            @NotBlank String displayName,
            String studentMatricule,
            boolean mfaEnabled
    ) {
    }

    public record UpdateUserStatusRequest(@NotBlank String status, String motif) {
    }

    public record PermissionView(UUID id, String code, String label, String category, String description) {
    }

    public record RoleView(UUID id, String code, String label, String description, boolean systemRole,
                           List<PermissionView> permissions) {
    }

    public record PermissionMatrixRow(String roleCode, String roleLabel, List<String> permissions) {
    }

    public record AssignmentView(
            UUID id,
            UUID userId,
            String userEmail,
            String userName,
            String roleCode,
            String roleLabel,
            String establishmentCode,
            UUID sessionId,
            Instant validFrom,
            Instant validTo,
            boolean active,
            String motif
    ) {
    }

    public record CreateAssignmentRequest(
            @NotNull UUID userId,
            @NotBlank String roleCode,
            String establishmentCode,
            UUID sessionId,
            Instant validFrom,
            Instant validTo,
            String motif
    ) {
    }

    public record DeactivateAssignmentRequest(String motif) {
    }
}
