package cm.sji.delibera.shared.security;

import java.util.Set;
import java.util.UUID;

public record UserPrincipal(
        UUID userId,
        String email,
        String displayName,
        Set<String> roles,
        Set<String> permissions,
        Set<String> establishmentCodes,
        boolean global,
        boolean mfaEnabled
) {
    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    public boolean canAccessEstablishment(String code) {
        return global || code == null || establishmentCodes.contains(code);
    }
}
