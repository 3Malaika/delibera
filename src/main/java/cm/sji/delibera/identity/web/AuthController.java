package cm.sji.delibera.identity.web;

import cm.sji.delibera.identity.service.IdentityService;
import cm.sji.delibera.identity.web.IdentityDtos.AuthResponse;
import cm.sji.delibera.identity.web.IdentityDtos.LoginRequest;
import cm.sji.delibera.identity.web.IdentityDtos.UserView;
import cm.sji.delibera.shared.security.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentification", description = "SSO et compte de secours contrôlé")
public class AuthController {

    private final IdentityService identityService;
    private final AuthorizationService authorizationService;

    public AuthController(IdentityService identityService, AuthorizationService authorizationService) {
        this.identityService = identityService;
        this.authorizationService = authorizationService;
    }

    @PostMapping("/login")
    @Operation(summary = "Ouvrir une session (démonstration : compte de secours local)")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        String ip = servletRequest.getRemoteAddr();
        String userAgent = servletRequest.getHeader("User-Agent");
        return identityService.login(request, ip, userAgent);
    }

    @GetMapping("/me")
    @Operation(summary = "Profil, rôles, permissions et établissements de la session courante")
    public UserView me() {
        return identityService.currentUser(authorizationService.principal().userId());
    }
}
