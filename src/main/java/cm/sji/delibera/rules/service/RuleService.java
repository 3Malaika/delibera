package cm.sji.delibera.rules.service;

import cm.sji.delibera.academic.domain.AcademicYear;
import cm.sji.delibera.academic.domain.DeliberationResult;
import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.academic.domain.Student;
import cm.sji.delibera.academic.repo.AcademicYearRepository;
import cm.sji.delibera.academic.repo.DeliberationResultRepository;
import cm.sji.delibera.academic.repo.EstablishmentRepository;
import cm.sji.delibera.academic.repo.StudentRepository;
import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.rules.domain.RuleCondition;
import cm.sji.delibera.rules.domain.RuleDefinition;
import cm.sji.delibera.rules.domain.RuleStatus;
import cm.sji.delibera.rules.domain.RuleVersion;
import cm.sji.delibera.rules.repo.RuleDefinitionRepository;
import cm.sji.delibera.rules.repo.RuleVersionRepository;
import cm.sji.delibera.rules.web.RuleDtos.ConditionInput;
import cm.sji.delibera.rules.web.RuleDtos.ConditionView;
import cm.sji.delibera.rules.web.RuleDtos.CreateRuleRequest;
import cm.sji.delibera.rules.web.RuleDtos.CreateVersionRequest;
import cm.sji.delibera.rules.web.RuleDtos.RuleView;
import cm.sji.delibera.rules.web.RuleDtos.SimulationDecision;
import cm.sji.delibera.rules.web.RuleDtos.SimulationResult;
import cm.sji.delibera.rules.web.RuleDtos.TransitionResult;
import cm.sji.delibera.rules.web.RuleDtos.VersionView;
import cm.sji.delibera.shared.api.ApiException;
import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.security.UserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class RuleService {

    private static final Set<String> SUPPORTED_CONDITION_KINDS =
            Set.of("ANNUAL_CREDITS", "CUMULATIVE_CREDITS", "AVERAGE");

    private final RuleDefinitionRepository rules;
    private final RuleVersionRepository versions;
    private final EstablishmentRepository establishments;
    private final AcademicYearRepository academicYears;
    private final StudentRepository students;
    private final DeliberationResultRepository results;
    private final AuditService auditService;

    public RuleService(
            RuleDefinitionRepository rules,
            RuleVersionRepository versions,
            EstablishmentRepository establishments,
            AcademicYearRepository academicYears,
            StudentRepository students,
            DeliberationResultRepository results,
            AuditService auditService
    ) {
        this.rules = rules;
        this.versions = versions;
        this.establishments = establishments;
        this.academicYears = academicYears;
        this.students = students;
        this.results = results;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<RuleView> list(String establishmentCode) {
        List<RuleDefinition> definitions = establishmentCode == null || establishmentCode.isBlank()
                ? rules.findAllByOrderByCreatedAtDesc()
                : rules.findByEstablishmentCodeOrderByCreatedAtDesc(establishmentCode);
        return definitions.stream().map(this::toView).toList();
    }

    @Transactional(readOnly = true)
    public RuleView get(UUID ruleId) {
        return toView(rules.findById(ruleId).orElseThrow(() -> ApiException.notFound("Règle")));
    }

    @Transactional
    public RuleView create(CreateRuleRequest request) {
        if (rules.findByKey(request.key()).isPresent()) {
            throw ApiException.conflict("RULE_KEY_EXISTS", "Une règle porte déjà cette clé.");
        }
        Establishment establishment = establishments.findByCode(request.establishmentCode())
                .orElseThrow(() -> ApiException.notFound("Établissement " + request.establishmentCode()));
        academicYears.findByLabel(request.academicYearLabel())
                .orElseThrow(() -> ApiException.notFound("Année académique " + request.academicYearLabel()));
        if (request.fromLevel() > request.toLevel()) {
            throw ApiException.badRequest("INVALID_TRANSITION", "Le niveau de départ dépasse le niveau d’arrivée.");
        }
        UserPrincipal principal = auditCurrent();

        RuleDefinition definition = new RuleDefinition();
        definition.setKey(request.key().trim());
        definition.setEstablishment(establishment);
        definition.setLabel(request.label().trim());
        definition.setCycleCode(request.cycleCode());
        definition.setProgrammeCode(request.programmeCode());
        definition.setSpecialityCode(request.specialityCode());
        definition.setFromLevel(request.fromLevel());
        definition.setToLevel(request.toLevel());
        definition.setAcademicYearLabel(request.academicYearLabel());
        definition.setCreatedBy(principal == null ? null : principal.userId());
        rules.save(definition);

        RuleVersion version = new RuleVersion();
        version.setRule(definition);
        version.setVersionNumber(1);
        version.setStatus(RuleStatus.DRAFT);
        version.setEffectiveFrom(request.effectiveFrom());
        version.setEffectiveTo(request.effectiveTo());
        version.setSimulation(request.simulation());
        version.setJustification(request.justification());
        version.setCreatedBy(principal == null ? null : principal.userId());
        version.setFrozen(false);
        applyConditions(version, request.conditions());
        versions.save(version);

        auditService.appendCurrent("RULE_CREATED", "RULE", definition.getKey(), null,
                Map.of("label", definition.getLabel(), "version", 1, "simulation", version.isSimulation()),
                request.justification(), establishment.getCode(), null);
        return toView(definition);
    }

    @Transactional
    public RuleView createVersion(UUID ruleId, CreateVersionRequest request) {
        RuleDefinition definition = rules.findById(ruleId).orElseThrow(() -> ApiException.notFound("Règle"));
        int next = versions.findFirstByRuleIdOrderByVersionNumberDesc(ruleId)
                .map(version -> version.getVersionNumber() + 1)
                .orElse(1);
        UserPrincipal principal = auditCurrent();
        RuleVersion version = new RuleVersion();
        version.setRule(definition);
        version.setVersionNumber(next);
        version.setStatus(RuleStatus.DRAFT);
        version.setEffectiveFrom(request.effectiveFrom());
        version.setEffectiveTo(request.effectiveTo());
        version.setSimulation(request.simulation());
        version.setJustification(request.justification());
        version.setCreatedBy(principal == null ? null : principal.userId());
        applyConditions(version, request.conditions());
        versions.save(version);
        auditService.appendCurrent("RULE_VERSION_CREATED", "RULE", definition.getKey(), null,
                Map.of("version", next, "simulation", version.isSimulation()), request.justification(),
                definition.getEstablishment().getCode(), null);
        return toView(definition);
    }

    @Transactional
    public VersionView updateDraft(UUID ruleId, UUID versionId, CreateVersionRequest request) {
        RuleVersion version = requireVersion(ruleId, versionId);
        requireDraft(version);
        version.setEffectiveFrom(request.effectiveFrom());
        version.setEffectiveTo(request.effectiveTo());
        version.setSimulation(request.simulation());
        version.setJustification(request.justification());
        version.getConditions().clear();
        applyConditions(version, request.conditions());
        versions.save(version);
        auditService.appendCurrent("RULE_DRAFT_UPDATED", "RULE", version.getRule().getKey(), null,
                Map.of("version", version.getVersionNumber()), request.justification(),
                version.getRule().getEstablishment().getCode(), null);
        return toVersionView(version);
    }

    @Transactional
    public TransitionResult submit(UUID ruleId, UUID versionId, String motif) {
        RuleVersion version = requireVersion(ruleId, versionId);
        requireDraft(version);
        if (version.getConditions().isEmpty()) {
            throw ApiException.badRequest("EMPTY_RULE", "Une règle sans condition ne peut pas être soumise.");
        }
        version.setStatus(RuleStatus.SUBMITTED);
        version.setSubmittedAt(Instant.now());
        version.setFrozen(true);
        versions.save(version);
        auditService.appendCurrent("RULE_SUBMITTED", "RULE", version.getRule().getKey(), null,
                Map.of("version", version.getVersionNumber()), motif,
                version.getRule().getEstablishment().getCode(), null);
        return new TransitionResult(ruleId, version.getStatus().name(), version.getVersionNumber());
    }

    @Transactional
    public TransitionResult approve(UUID ruleId, UUID versionId, String motif) {
        RuleVersion version = requireVersion(ruleId, versionId);
        if (version.getStatus() != RuleStatus.SUBMITTED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Seule une règle soumise peut être approuvée.");
        }
        UserPrincipal principal = auditCurrent();
        if (principal != null && version.getCreatedBy() != null
                && principal.userId().equals(version.getCreatedBy())) {
            throw ApiException.forbidden("SEGREGATION_OF_DUTIES",
                    "L’auteur d’une règle ne peut pas approuver sa propre version.");
        }
        version.setStatus(RuleStatus.APPROVED);
        version.setApprovedAt(Instant.now());
        version.setApprovedBy(principal == null ? null : principal.userId());
        versions.save(version);
        auditService.appendCurrent("RULE_APPROVED", "RULE", version.getRule().getKey(), null,
                Map.of("version", version.getVersionNumber()), motif,
                version.getRule().getEstablishment().getCode(), null);
        return new TransitionResult(ruleId, version.getStatus().name(), version.getVersionNumber());
    }

    @Transactional
    public TransitionResult reject(UUID ruleId, UUID versionId, String motif) {
        RuleVersion version = requireVersion(ruleId, versionId);
        if (version.getStatus() != RuleStatus.SUBMITTED && version.getStatus() != RuleStatus.APPROVED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Cette version ne peut pas être rejetée.");
        }
        version.setStatus(RuleStatus.REJECTED);
        versions.save(version);
        auditService.appendCurrent("RULE_REJECTED", "RULE", version.getRule().getKey(), null,
                Map.of("version", version.getVersionNumber()), motif,
                version.getRule().getEstablishment().getCode(), null);
        return new TransitionResult(ruleId, version.getStatus().name(), version.getVersionNumber());
    }

    @Transactional
    public TransitionResult activate(UUID ruleId, UUID versionId, String motif) {
        RuleVersion version = requireVersion(ruleId, versionId);
        if (version.getStatus() != RuleStatus.APPROVED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Seule une règle approuvée peut être activée.");
        }
        if (version.isSimulation()) {
            throw ApiException.conflict("SIMULATION_CANNOT_BE_ACTIVATED",
                    "Une règle de simulation ne peut jamais produire de décision officielle.");
        }
        RuleDefinition definition = version.getRule();
        // One active version per scope and date: archive the previous active one.
        rules.findByEstablishmentCodeOrderByCreatedAtDesc(definition.getEstablishment().getCode()).stream()
                .filter(other -> sameScope(other, definition))
                .flatMap(other -> versions.findByRuleIdAndStatus(other.getId(), RuleStatus.ACTIVE).stream())
                .filter(active -> !active.getId().equals(version.getId()))
                .forEach(active -> {
                    active.setStatus(RuleStatus.ARCHIVED);
                    versions.save(active);
                    auditService.appendCurrent("RULE_ARCHIVED", "RULE", active.getRule().getKey(), null,
                            Map.of("version", active.getVersionNumber(), "replacedBy", version.getVersionNumber()),
                            motif, definition.getEstablishment().getCode(), null);
                });
        version.setStatus(RuleStatus.ACTIVE);
        version.setActivatedAt(Instant.now());
        version.setFrozen(true);
        versions.save(version);
        auditService.appendCurrent("RULE_ACTIVATED", "RULE", definition.getKey(), null,
                Map.of("version", version.getVersionNumber()), motif,
                definition.getEstablishment().getCode(), null);
        return new TransitionResult(ruleId, version.getStatus().name(), version.getVersionNumber());
    }

    @Transactional(readOnly = true)
    public SimulationResult simulate(UUID ruleId, UUID versionId) {
        RuleVersion version = requireVersion(ruleId, versionId);
        RuleDefinition definition = version.getRule();
        List<Student> inScope = students
                .findByEstablishmentCodeAndActiveTrueOrderByLastNameAsc(definition.getEstablishment().getCode())
                .stream()
                .filter(student -> student.getLevel() >= definition.getFromLevel()
                        && student.getLevel() <= definition.getToLevel())
                .toList();
        List<DeliberationResult> resultRows = results.findAll().stream()
                .filter(result -> inScope.stream().anyMatch(student -> student.getId().equals(result.getStudent().getId())))
                .toList();
        Map<String, Long> counts = new LinkedHashMap<>();
        long evaluated = 0;
        for (DeliberationResult result : resultRows) {
            String decision = evaluate(version, result);
            if (decision != null) {
                counts.merge(decision, 1L, Long::sum);
                evaluated++;
            }
        }
        List<String> notes = new ArrayList<>();
        notes.add("Simulation uniquement : aucun résultat officiel n’est produit.");
        notes.add("Les valeurs de seuil proviennent exclusivement de la version de règle, jamais du code.");
        if (resultRows.isEmpty()) {
            notes.add("Aucune donnée de délibération disponible : la simulation ne peut pas être chiffrée.");
        }
        return new SimulationResult(
                ruleId,
                definition.getKey(),
                version.getVersionNumber(),
                version.isSimulation(),
                inScope.size(),
                evaluated,
                counts.entrySet().stream().map(entry -> new SimulationDecision(entry.getKey(), entry.getValue())).toList(),
                notes
        );
    }

    // ---------------------------------------------------------------- helpers

    private String evaluate(RuleVersion version, DeliberationResult result) {
        boolean allMatch = true;
        for (RuleCondition condition : version.getConditions()) {
            if (!matches(condition, result)) {
                allMatch = false;
                break;
            }
        }
        return allMatch ? "PASSAGE_PROPOSE" : "REVUE_REQUISE";
    }

    private boolean matches(RuleCondition condition, DeliberationResult result) {
        BigDecimal actual = switch (condition.getKind()) {
            case "ANNUAL_CREDITS" -> result.getAnnualCredits();
            case "CUMULATIVE_CREDITS" -> result.getCumulativeCredits();
            case "AVERAGE" -> result.getAverage();
            default -> null;
        };
        if (actual == null || condition.getValue() == null) {
            return false;
        }
        int comparison = actual.compareTo(condition.getValue());
        return switch (condition.getOperator()) {
            case ">=" -> comparison >= 0;
            case ">" -> comparison > 0;
            case "<=" -> comparison <= 0;
            case "<" -> comparison < 0;
            case "=" -> comparison == 0;
            default -> false;
        };
    }

    private boolean sameScope(RuleDefinition a, RuleDefinition b) {
        return a.getId().equals(b.getId())
                || (Objects.equals(a.getCycleCode(), b.getCycleCode())
                && Objects.equals(a.getProgrammeCode(), b.getProgrammeCode())
                && Objects.equals(a.getSpecialityCode(), b.getSpecialityCode())
                && a.getFromLevel() == b.getFromLevel()
                && a.getToLevel() == b.getToLevel()
                && a.getEstablishment().getId().equals(b.getEstablishment().getId()));
    }

    private void requireDraft(RuleVersion version) {
        if (version.getStatus() != RuleStatus.DRAFT || version.isFrozen()) {
            throw ApiException.conflict("RULE_IMMUTABLE",
                    "Une version soumise ou publiée est immuable : créez une nouvelle version.");
        }
    }

    private RuleVersion requireVersion(UUID ruleId, UUID versionId) {
        RuleVersion version = versions.findById(versionId)
                .orElseThrow(() -> ApiException.notFound("Version de règle"));
        if (!version.getRule().getId().equals(ruleId)) {
            throw ApiException.notFound("Version de règle");
        }
        return version;
    }

    private void applyConditions(RuleVersion version, List<ConditionInput> inputs) {
        if (inputs == null) {
            return;
        }
        int index = 0;
        for (ConditionInput input : inputs) {
            if (!SUPPORTED_CONDITION_KINDS.contains(input.kind())) {
                throw ApiException.badRequest("UNSUPPORTED_CONDITION",
                        "Type de condition non pris en charge : " + input.kind()
                                + ". Types acceptés : " + String.join(", ", SUPPORTED_CONDITION_KINDS) + ".");
            }
            RuleCondition condition = new RuleCondition();
            condition.setRuleVersion(version);
            condition.setGroupCode(input.groupCode() == null || input.groupCode().isBlank() ? "normal" : input.groupCode());
            condition.setKind(input.kind());
            condition.setOperator(input.operator());
            condition.setValue(input.value());
            condition.setTargetLevel(input.targetLevel());
            condition.setUeCode(input.ueCode());
            condition.setLabel(input.label());
            condition.setSortOrder(input.sortOrder() > 0 ? input.sortOrder() : ++index);
            version.getConditions().add(condition);
        }
    }

    private UserPrincipal auditCurrent() {
        return AuditService.currentPrincipal();
    }

    private RuleView toView(RuleDefinition definition) {
        List<VersionView> versionViews = versions.findByRuleIdOrderByVersionNumberDesc(definition.getId()).stream()
                .sorted(Comparator.comparingInt(RuleVersion::getVersionNumber).reversed())
                .map(this::toVersionView)
                .toList();
        return new RuleView(
                definition.getId(), definition.getKey(), definition.getLabel(),
                definition.getEstablishment().getCode(), definition.getCycleCode(), definition.getProgrammeCode(),
                definition.getSpecialityCode(), definition.getFromLevel(), definition.getToLevel(),
                definition.getAcademicYearLabel(), versionViews
        );
    }

    private VersionView toVersionView(RuleVersion version) {
        return new VersionView(
                version.getId(), version.getVersionNumber(), version.getStatus().name(),
                version.getEffectiveFrom(), version.getEffectiveTo(), version.isSimulation(),
                version.getJustification(), version.getCreatedBy(), version.getApprovedBy(),
                version.getApprovedAt(), version.getActivatedAt(), version.isFrozen(),
                version.getConditions().stream()
                        .sorted(Comparator.comparingInt(RuleCondition::getSortOrder))
                        .map(condition -> new ConditionView(
                                condition.getId(), condition.getGroupCode(), condition.getKind(),
                                condition.getOperator(), condition.getValue(), condition.getTargetLevel(),
                                condition.getUeCode(), condition.getLabel(), condition.getSortOrder()))
                        .toList()
        );
    }
}
