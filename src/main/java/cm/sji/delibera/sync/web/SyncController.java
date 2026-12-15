package cm.sji.delibera.sync.web;

import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.security.Permissions;
import cm.sji.delibera.sync.web.SyncService.CommandRequest;
import cm.sji.delibera.sync.web.SyncService.CommandView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sync")
@Tag(name = "Synchronisation mobile", description = "Commandes idempotentes, quarantaine des versions obsolètes")
public class SyncController {

    private final SyncService syncService;
    private final AuthorizationService authorizationService;

    public SyncController(SyncService syncService, AuthorizationService authorizationService) {
        this.syncService = syncService;
        this.authorizationService = authorizationService;
    }

    @PostMapping("/commands")
    @Operation(summary = "Pousser une commande mobile idempotente")
    public CommandView push(@Valid @RequestBody CommandRequest request) {
        authorizationService.require(Permissions.SYNC_WRITE);
        String scoped = authorizationService.scopedEstablishment(request.establishmentCode());
        return syncService.push(request, scoped);
    }

    @GetMapping("/commands")
    @Operation(summary = "Lister les commandes reçues")
    public List<CommandView> list(@RequestParam(required = false) String establishmentCode) {
        authorizationService.require(Permissions.SYNC_WRITE);
        return syncService.list(authorizationService.scopedEstablishment(establishmentCode));
    }
}
