package cm.sji.delibera.academic.web;

import cm.sji.delibera.academic.domain.DeliberationSession;
import cm.sji.delibera.academic.repo.DeliberationResultRepository;
import cm.sji.delibera.academic.repo.DeliberationSessionRepository;
import cm.sji.delibera.academic.service.AcademicService;
import cm.sji.delibera.academic.web.AcademicDtos.AcademicYearRequest;
import cm.sji.delibera.academic.web.AcademicDtos.AcademicYearView;
import cm.sji.delibera.academic.web.AcademicDtos.ClassGroupRequest;
import cm.sji.delibera.academic.web.AcademicDtos.ClassGroupView;
import cm.sji.delibera.academic.web.AcademicDtos.CycleNode;
import cm.sji.delibera.academic.web.AcademicDtos.CycleRequest;
import cm.sji.delibera.academic.web.AcademicDtos.EcRequest;
import cm.sji.delibera.academic.web.AcademicDtos.EcView;
import cm.sji.delibera.academic.web.AcademicDtos.EstablishmentRequest;
import cm.sji.delibera.academic.web.AcademicDtos.EstablishmentView;
import cm.sji.delibera.academic.web.AcademicDtos.EvaluationRequest;
import cm.sji.delibera.academic.web.AcademicDtos.EvaluationView;
import cm.sji.delibera.academic.web.AcademicDtos.LevelNode;
import cm.sji.delibera.academic.web.AcademicDtos.LevelRequest;
import cm.sji.delibera.academic.web.AcademicDtos.MetaView;
import cm.sji.delibera.academic.web.AcademicDtos.ProgrammeNode;
import cm.sji.delibera.academic.web.AcademicDtos.ProgrammeRequest;
import cm.sji.delibera.academic.web.AcademicDtos.ReferentialTree;
import cm.sji.delibera.academic.web.AcademicDtos.ResultCount;
import cm.sji.delibera.academic.web.AcademicDtos.SemesterRequest;
import cm.sji.delibera.academic.web.AcademicDtos.SemesterView;
import cm.sji.delibera.academic.web.AcademicDtos.SessionView;
import cm.sji.delibera.academic.web.AcademicDtos.SpecialityRequest;
import cm.sji.delibera.academic.web.AcademicDtos.SpecialityView;
import cm.sji.delibera.academic.web.AcademicDtos.StudentRequest;
import cm.sji.delibera.academic.web.AcademicDtos.StudentView;
import cm.sji.delibera.academic.web.AcademicDtos.UeRequest;
import cm.sji.delibera.academic.web.AcademicDtos.UeView;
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

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Référentiels académiques", description = "Établissements, structure académique, UE/EC et évaluations")
public class AcademicController {

    private final AcademicService academicService;
    private final AuthorizationService authorizationService;
    private final DeliberationSessionRepository sessions;
    private final DeliberationResultRepository results;

    public AcademicController(
            AcademicService academicService,
            AuthorizationService authorizationService,
            DeliberationSessionRepository sessions,
            DeliberationResultRepository results
    ) {
        this.academicService = academicService;
        this.authorizationService = authorizationService;
        this.sessions = sessions;
        this.results = results;
    }

    @GetMapping("/meta")
    @Operation(summary = "Métadonnées de l’application (établissements, années, types d’évaluation)")
    public MetaView meta() {
        authorizationService.principal();
        return academicService.meta();
    }

    @GetMapping("/establishments")
    @Operation(summary = "Lister les établissements")
    public List<EstablishmentView> establishments() {
        authorizationService.require(Permissions.REFERENTIAL_READ);
        return academicService.listEstablishments();
    }

    @PostMapping("/establishments")
    @Operation(summary = "Créer un établissement (aucune modification de code requise)")
    public EstablishmentView createEstablishment(@Valid @RequestBody EstablishmentRequest request) {
        authorizationService.require(Permissions.REFERENTIAL_WRITE);
        if (!authorizationService.isGlobal()) {
            throw cm.sji.delibera.shared.api.ApiException.forbidden("GLOBAL_REQUIRED",
                    "La création d’un établissement est réservée à un administrateur global.");
        }
        return academicService.createEstablishment(request);
    }

    @PatchMapping("/establishments/{code}")
    @Operation(summary = "Mettre à jour un établissement")
    public EstablishmentView updateEstablishment(@PathVariable String code,
                                                 @Valid @RequestBody EstablishmentRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, code);
        return academicService.updateEstablishment(code, request);
    }

    @GetMapping("/referentials")
    @Operation(summary = "Arbre complet du référentiel d’un établissement")
    public ReferentialTree referential(@RequestParam String establishmentCode) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_READ, establishmentCode);
        return academicService.referential(establishmentCode);
    }

    @GetMapping("/academic-years")
    @Operation(summary = "Lister les années académiques")
    public List<AcademicYearView> academicYears() {
        authorizationService.require(Permissions.REFERENTIAL_READ);
        return academicService.listAcademicYears();
    }

    @PatchMapping("/academic-years/{id}")
    @Operation(summary = "Mettre à jour une année académique")
    public AcademicYearView updateAcademicYear(@PathVariable UUID id,
                                               @Valid @RequestBody AcademicYearRequest request) {
        authorizationService.require(Permissions.REFERENTIAL_WRITE);
        return academicService.updateAcademicYear(id, request);
    }

    @PostMapping("/cycles")
    public CycleNode createCycle(@Valid @RequestBody CycleRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createCycle(request);
    }

    @PostMapping("/programmes")
    public ProgrammeNode createProgramme(@Valid @RequestBody ProgrammeRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createProgramme(request);
    }

    @PostMapping("/specialities")
    public SpecialityView createSpeciality(@Valid @RequestBody SpecialityRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createSpeciality(request);
    }

    @PostMapping("/levels")
    public LevelNode createLevel(@Valid @RequestBody LevelRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createLevel(request);
    }

    @PostMapping("/classes")
    public ClassGroupView createClass(@Valid @RequestBody ClassGroupRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createClassGroup(request);
    }

    @PostMapping("/semesters")
    public SemesterView createSemester(@Valid @RequestBody SemesterRequest request) {
        authorizationService.require(Permissions.REFERENTIAL_WRITE);
        return academicService.createSemester(request);
    }

    @GetMapping("/ues")
    @Operation(summary = "Lister les UE d’un établissement, éventuellement d’une filière")
    public List<UeView> ues(@RequestParam String establishmentCode,
                            @RequestParam(required = false) String programmeCode) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_READ, establishmentCode);
        return academicService.listUes(establishmentCode, programmeCode);
    }

    @PostMapping("/ues")
    public UeView createUe(@Valid @RequestBody UeRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createUe(request);
    }

    @PatchMapping("/ues/{id}")
    public UeView updateUe(@PathVariable UUID id, @Valid @RequestBody UeRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.updateUe(id, request);
    }

    @GetMapping("/ues/{id}/ecs")
    public List<EcView> ecs(@PathVariable UUID id) {
        authorizationService.require(Permissions.REFERENTIAL_READ);
        return academicService.listEcs(id);
    }

    @PostMapping("/ues/{id}/ecs")
    public EcView createEc(@PathVariable UUID id, @Valid @RequestBody EcRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createEc(id, request);
    }

    @GetMapping("/ues/{id}/evaluations")
    public List<EvaluationView> evaluations(@PathVariable UUID id) {
        authorizationService.require(Permissions.REFERENTIAL_READ);
        return academicService.listEvaluations(id);
    }

    @PostMapping("/ues/{id}/evaluations")
    public EvaluationView createEvaluation(@PathVariable UUID id,
                                           @Valid @RequestBody EvaluationRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createEvaluation(id, request);
    }

    @GetMapping("/students")
    @Operation(summary = "Lister les étudiants d’un établissement")
    public List<StudentView> students(@RequestParam String establishmentCode) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_READ, establishmentCode);
        return academicService.listStudents(establishmentCode);
    }

    @PostMapping("/students")
    public StudentView createStudent(@Valid @RequestBody StudentRequest request) {
        authorizationService.requireEstablishment(Permissions.REFERENTIAL_WRITE, request.establishmentCode());
        return academicService.createStudent(request);
    }

    @GetMapping("/sessions")
    @Operation(summary = "Lister les sessions de délibération (lecture seule dans ce module)")
    public List<SessionView> sessionList(@RequestParam(required = false) String establishmentCode) {
        authorizationService.require(Permissions.SESSION_READ);
        String scoped = authorizationService.scopedEstablishment(establishmentCode);
        List<DeliberationSession> list = scoped == null
                ? sessions.findAllByOrderByCreatedAtDesc()
                : sessions.findByEstablishmentCodeOrderByCreatedAtDesc(scoped);
        return list.stream().map(session -> new SessionView(
                session.getId(), session.getCode(), session.getStatus().name(), session.getCreatedAt(),
                new AcademicYearView(session.getAcademicYear().getId(), session.getAcademicYear().getLabel(),
                        session.getAcademicYear().getStartsOn(), session.getAcademicYear().getEndsOn(),
                        session.getAcademicYear().getStatus().name()),
                new EstablishmentView(session.getEstablishment().getId(), session.getEstablishment().getCode(),
                        session.getEstablishment().getName(), session.getEstablishment().getAccentColor(),
                        session.getEstablishment().isActive()),
                new ResultCount(results.countBySessionId(session.getId()))
        )).toList();
    }
}
