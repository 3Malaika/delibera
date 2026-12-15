package cm.sji.delibera.rules.web;

import cm.sji.delibera.rules.service.RuleService;
import cm.sji.delibera.rules.web.RuleDtos.CreateRuleRequest;
import cm.sji.delibera.rules.web.RuleDtos.CreateVersionRequest;
import cm.sji.delibera.rules.web.RuleDtos.RuleView;
import cm.sji.delibera.rules.web.RuleDtos.SimulationResult;
import cm.sji.delibera.rules.web.RuleDtos.TransitionRequest;
import cm.sji.delibera.rules.web.RuleDtos.TransitionResult;
import cm.sji.delibera.rules.web.RuleDtos.VersionView;
import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.security.Permissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

/**
 * Rule lifecycle (issue #4 mould). A published version is immutable: any change
 * creates a new version. Simulation versions can never be activated, hence never
 * produce an official decision.
 */
@RestController
@RequestMapping("/api/v1/rules")
@Tag(name = "Règles académiques", description = "Cycle de vie versionné, approbation et simulation")
public class RuleController {

    private final RuleService ruleService;
    private final AuthorizationService authorizationService;

    public RuleController(RuleService ruleService, AuthorizationService authorizationService) {
        this.ruleService = ruleService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "Lister les règles visibles")
    public List<RuleView> list(@RequestParam(required = false) String establishmentCode) {
        authorizationService.require(Permissions.RULE_READ);
        String scoped = authorizationService.scopedEstablishment(establishmentCode);
        return ruleService.list(scoped);
    }

    @GetMapping("/{ruleId}")
    @Operation(summary = "Consulter une règle et toutes ses versions")
    public RuleView get(@PathVariable UUID ruleId) {
        authorizationService.require(Permissions.RULE_READ);
        RuleView view = ruleService.get(ruleId);
        authorizationService.requireEstablishment(Permissions.RULE_READ, view.establishmentCode());
        return view;
    }

    @PostMapping
    @Operation(summary = "Créer une règle et sa première version en brouillon")
    public RuleView create(@Valid @RequestBody CreateRuleRequest request) {
        authorizationService.requireEstablishment(Permissions.RULE_WRITE, request.establishmentCode());
        return ruleService.create(request);
    }

    @PostMapping("/{ruleId}/versions")
    @Operation(summary = "Créer une nouvelle version (une version publiée n'est jamais modifiée)")
    public RuleView createVersion(@PathVariable UUID ruleId, @Valid @RequestBody CreateVersionRequest request) {
        ensureWrite(ruleId);
        return ruleService.createVersion(ruleId, request);
    }

    @PatchMapping("/{ruleId}/versions/{versionId}")
    @Operation(summary = "Modifier un brouillon uniquement")
    public VersionView updateDraft(@PathVariable UUID ruleId, @PathVariable UUID versionId,
                                   @Valid @RequestBody CreateVersionRequest request) {
        ensureWrite(ruleId);
        return ruleService.updateDraft(ruleId, versionId, request);
    }

    @PostMapping("/{ruleId}/versions/{versionId}/submit")
    @Operation(summary = "Soumettre une version à approbation")
    public TransitionResult submit(@PathVariable UUID ruleId, @PathVariable UUID versionId,
                                   @RequestBody(required = false) TransitionRequest request) {
        ensureWrite(ruleId);
        return ruleService.submit(ruleId, versionId, motif(request));
    }

    @PostMapping("/{ruleId}/versions/{versionId}/approve")
    @Operation(summary = "Approuver une version soumise (séparation des rôles)")
    public TransitionResult approve(@PathVariable UUID ruleId, @PathVariable UUID versionId,
                                    @RequestBody(required = false) TransitionRequest request) {
        ensureApproval(ruleId);
        return ruleService.approve(ruleId, versionId, motif(request));
    }

    @PostMapping("/{ruleId}/versions/{versionId}/reject")
    @Operation(summary = "Rejeter une version soumise ou approuvée")
    public TransitionResult reject(@PathVariable UUID ruleId, @PathVariable UUID versionId,
                                   @RequestBody(required = false) TransitionRequest request) {
        ensureApproval(ruleId);
        return ruleService.reject(ruleId, versionId, motif(request));
    }

    @PostMapping("/{ruleId}/versions/{versionId}/activate")
    @Operation(summary = "Activer une version approuvée, jamais une simulation")
    public TransitionResult activate(@PathVariable UUID ruleId, @PathVariable UUID versionId,
                                     @RequestBody(required = false) TransitionRequest request) {
        ensureApproval(ruleId);
        return ruleService.activate(ruleId, versionId, motif(request));
    }

    @GetMapping("/{ruleId}/versions/{versionId}/simulate")
    @Operation(summary = "Simuler une version sans produire de décision officielle")
    public SimulationResult simulate(@PathVariable UUID ruleId, @PathVariable UUID versionId) {
        authorizationService.require(Permissions.RULE_SIMULATE);
        authorizationService.requireEstablishment(Permissions.RULE_SIMULATE,
                ruleService.get(ruleId).establishmentCode());
        return ruleService.simulate(ruleId, versionId);
    }

    private void ensureWrite(UUID ruleId) {
        authorizationService.require(Permissions.RULE_WRITE);
        authorizationService.requireEstablishment(Permissions.RULE_WRITE,
                ruleService.get(ruleId).establishmentCode());
    }

    private void ensureApproval(UUID ruleId) {
        authorizationService.require(Permissions.RULE_APPROVE);
        authorizationService.requireEstablishment(Permissions.RULE_APPROVE,
                ruleService.get(ruleId).establishmentCode());
    }

    private String motif(TransitionRequest request) {
        return request == null ? null : request.motif();
    }
}
