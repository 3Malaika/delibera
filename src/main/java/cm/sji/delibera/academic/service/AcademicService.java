package cm.sji.delibera.academic.service;

import cm.sji.delibera.academic.domain.AcademicYear;
import cm.sji.delibera.academic.domain.AcademicYearStatus;
import cm.sji.delibera.academic.domain.ClassGroup;
import cm.sji.delibera.academic.domain.Cycle;
import cm.sji.delibera.academic.domain.Ec;
import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.academic.domain.Evaluation;
import cm.sji.delibera.academic.domain.EvaluationType;
import cm.sji.delibera.academic.domain.Level;
import cm.sji.delibera.academic.domain.Programme;
import cm.sji.delibera.academic.domain.Semester;
import cm.sji.delibera.academic.domain.Speciality;
import cm.sji.delibera.academic.domain.Student;
import cm.sji.delibera.academic.domain.Ue;
import cm.sji.delibera.academic.repo.AcademicYearRepository;
import cm.sji.delibera.academic.repo.ClassGroupRepository;
import cm.sji.delibera.academic.repo.CycleRepository;
import cm.sji.delibera.academic.repo.EcRepository;
import cm.sji.delibera.academic.repo.EstablishmentRepository;
import cm.sji.delibera.academic.repo.EvaluationRepository;
import cm.sji.delibera.academic.repo.EvaluationTypeRepository;
import cm.sji.delibera.academic.repo.LevelRepository;
import cm.sji.delibera.academic.repo.ProgrammeRepository;
import cm.sji.delibera.academic.repo.SemesterRepository;
import cm.sji.delibera.academic.repo.SpecialityRepository;
import cm.sji.delibera.academic.repo.StudentRepository;
import cm.sji.delibera.academic.repo.UeRepository;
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
import cm.sji.delibera.academic.web.AcademicDtos.EvaluationTypeView;
import cm.sji.delibera.academic.web.AcademicDtos.EvaluationView;
import cm.sji.delibera.academic.web.AcademicDtos.LevelNode;
import cm.sji.delibera.academic.web.AcademicDtos.LevelRequest;
import cm.sji.delibera.academic.web.AcademicDtos.MetaCycle;
import cm.sji.delibera.academic.web.AcademicDtos.MetaEstablishment;
import cm.sji.delibera.academic.web.AcademicDtos.MetaProgramme;
import cm.sji.delibera.academic.web.AcademicDtos.MetaView;
import cm.sji.delibera.academic.web.AcademicDtos.ProgrammeNode;
import cm.sji.delibera.academic.web.AcademicDtos.ProgrammeRequest;
import cm.sji.delibera.academic.web.AcademicDtos.ReferentialTree;
import cm.sji.delibera.academic.web.AcademicDtos.SemesterRequest;
import cm.sji.delibera.academic.web.AcademicDtos.SemesterView;
import cm.sji.delibera.academic.web.AcademicDtos.SpecialityRequest;
import cm.sji.delibera.academic.web.AcademicDtos.SpecialityView;
import cm.sji.delibera.academic.web.AcademicDtos.StudentRequest;
import cm.sji.delibera.academic.web.AcademicDtos.StudentView;
import cm.sji.delibera.academic.web.AcademicDtos.UeRequest;
import cm.sji.delibera.academic.web.AcademicDtos.UeView;
import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.shared.api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class AcademicService {

    private final EstablishmentRepository establishments;
    private final AcademicYearRepository academicYears;
    private final CycleRepository cycles;
    private final ProgrammeRepository programmes;
    private final SpecialityRepository specialities;
    private final LevelRepository levels;
    private final ClassGroupRepository classes;
    private final SemesterRepository semesters;
    private final EvaluationTypeRepository evaluationTypes;
    private final UeRepository ues;
    private final EcRepository ecs;
    private final EvaluationRepository evaluations;
    private final StudentRepository students;
    private final AuditService auditService;
    private final boolean demoMode;

    public AcademicService(
            EstablishmentRepository establishments,
            AcademicYearRepository academicYears,
            CycleRepository cycles,
            ProgrammeRepository programmes,
            SpecialityRepository specialities,
            LevelRepository levels,
            ClassGroupRepository classes,
            SemesterRepository semesters,
            EvaluationTypeRepository evaluationTypes,
            UeRepository ues,
            EcRepository ecs,
            EvaluationRepository evaluations,
            StudentRepository students,
            AuditService auditService,
            @Value("${delibera.demo.enabled:true}") boolean demoMode
    ) {
        this.establishments = establishments;
        this.academicYears = academicYears;
        this.cycles = cycles;
        this.programmes = programmes;
        this.specialities = specialities;
        this.levels = levels;
        this.classes = classes;
        this.semesters = semesters;
        this.evaluationTypes = evaluationTypes;
        this.ues = ues;
        this.ecs = ecs;
        this.evaluations = evaluations;
        this.students = students;
        this.auditService = auditService;
        this.demoMode = demoMode;
    }

    // ------------------------------------------------------------------ meta

    @Transactional(readOnly = true)
    public MetaView meta() {
        List<MetaEstablishment> establishmentViews = establishments.findAllByOrderByCodeAsc().stream()
                .filter(Establishment::isActive)
                .map(establishment -> new MetaEstablishment(
                        establishment.getId(),
                        establishment.getCode(),
                        establishment.getName(),
                        establishment.getAccentColor(),
                        cycles.findByEstablishmentCodeOrderByCodeAsc(establishment.getCode()).stream()
                                .map(cycle -> new MetaCycle(
                                        cycle.getId(),
                                        cycle.getCode(),
                                        cycle.getLabel(),
                                        programmes.findByCycleEstablishmentCodeOrderByCodeAsc(establishment.getCode()).stream()
                                                .filter(programme -> programme.getCycle().getId().equals(cycle.getId()))
                                                .map(programme -> new MetaProgramme(programme.getId(), programme.getCode(), programme.getLabel()))
                                                .toList()
                                ))
                                .toList()
                ))
                .toList();
        return new MetaView(
                establishmentViews,
                academicYears.findAllByOrderByStartsOnDesc().stream().map(this::toYearView).toList(),
                evaluationTypes.findAllByOrderByCodeAsc().stream().map(this::toEvaluationTypeView).toList(),
                demoMode
        );
    }

    // ------------------------------------------------------------ referential

    @Transactional(readOnly = true)
    public ReferentialTree referential(String establishmentCode) {
        Establishment establishment = establishments.findByCode(establishmentCode)
                .orElseThrow(() -> ApiException.notFound("Établissement " + establishmentCode));
        List<CycleNode> cycleNodes = cycles.findByEstablishmentCodeOrderByCodeAsc(establishmentCode).stream()
                .map(cycle -> new CycleNode(
                        cycle.getId(), cycle.getCode(), cycle.getLabel(), cycle.isActive(),
                        programmes.findByCycleEstablishmentCodeOrderByCodeAsc(establishmentCode).stream()
                                .filter(programme -> programme.getCycle().getId().equals(cycle.getId()))
                                .map(programme -> new ProgrammeNode(
                                        programme.getId(), programme.getCode(), programme.getLabel(), programme.isActive(),
                                        specialities.findByProgrammeCycleEstablishmentCodeOrderByCodeAsc(establishmentCode).stream()
                                                .filter(speciality -> speciality.getProgramme().getId().equals(programme.getId()))
                                                .map(speciality -> new SpecialityView(speciality.getId(), speciality.getCode(),
                                                        speciality.getLabel(), programme.getCode(), speciality.isActive()))
                                                .toList(),
                                        levels.findByProgrammeCycleEstablishmentCodeOrderByOrderIndexAsc(establishmentCode).stream()
                                                .filter(level -> level.getProgramme().getId().equals(programme.getId()))
                                                .map(level -> new LevelNode(
                                                        level.getId(), level.getCode(), level.getLabel(), level.getOrderIndex(), level.isActive(),
                                                        classes.findByLevelProgrammeCycleEstablishmentCodeOrderByCodeAsc(establishmentCode).stream()
                                                                .filter(classGroup -> classGroup.getLevel().getId().equals(level.getId()))
                                                                .map(this::toClassView)
                                                                .toList()
                                                ))
                                                .toList()
                                ))
                                .toList()
                ))
                .toList();
        return new ReferentialTree(
                toEstablishmentView(establishment),
                academicYears.findAllByOrderByStartsOnDesc().stream().map(this::toYearView).toList(),
                cycleNodes,
                semesters.findAllByOrderByOrderIndexAsc().stream().map(this::toSemesterView).toList(),
                evaluationTypes.findAllByOrderByCodeAsc().stream().map(this::toEvaluationTypeView).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<EstablishmentView> listEstablishments() {
        return establishments.findAllByOrderByCodeAsc().stream().map(this::toEstablishmentView).toList();
    }

    @Transactional
    public EstablishmentView updateEstablishment(String code, EstablishmentRequest request) {
        Establishment establishment = establishments.findByCode(code)
                .orElseThrow(() -> ApiException.notFound("Établissement " + code));
        Map<String, Object> before = Map.of("name", establishment.getName(), "active", establishment.isActive());
        if (request.name() != null && !request.name().isBlank()) {
            establishment.setName(request.name().trim());
        }
        if (request.accentColor() != null) {
            establishment.setAccentColor(request.accentColor());
        }
        if (request.active() != null) {
            establishment.setActive(request.active());
        }
        establishments.save(establishment);
        auditService.appendCurrent("ESTABLISHMENT_UPDATED", "ESTABLISHMENT", code, before,
                Map.of("name", establishment.getName(), "active", establishment.isActive()), null, code, null);
        return toEstablishmentView(establishment);
    }

    @Transactional
    public EstablishmentView createEstablishment(EstablishmentRequest request) {
        if (establishments.findByCode(request.code()).isPresent()) {
            throw ApiException.conflict("ESTABLISHMENT_EXISTS", "Cet établissement existe déjà.");
        }
        Establishment establishment = new Establishment();
        establishment.setCode(request.code().trim().toUpperCase());
        establishment.setName(request.name().trim());
        if (request.accentColor() != null) {
            establishment.setAccentColor(request.accentColor());
        }
        establishment.setActive(request.active() == null || request.active());
        establishments.save(establishment);
        auditService.appendCurrent("ESTABLISHMENT_CREATED", "ESTABLISHMENT", establishment.getCode(), null,
                Map.of("name", establishment.getName()), null, establishment.getCode(), null);
        return toEstablishmentView(establishment);
    }

    @Transactional(readOnly = true)
    public List<AcademicYearView> listAcademicYears() {
        return academicYears.findAllByOrderByStartsOnDesc().stream().map(this::toYearView).toList();
    }

    @Transactional
    public AcademicYearView updateAcademicYear(UUID id, AcademicYearRequest request) {
        AcademicYear year = academicYears.findById(id)
                .orElseThrow(() -> ApiException.notFound("Année académique"));
        Map<String, Object> before = Map.of("startsOn", year.getStartsOn().toString(),
                "endsOn", year.getEndsOn().toString(), "status", year.getStatus().name());
        year.setLabel(request.label());
        year.setStartsOn(request.startsOn());
        year.setEndsOn(request.endsOn());
        if (request.status() != null) {
            year.setStatus(AcademicYearStatus.valueOf(request.status()));
        }
        academicYears.save(year);
        auditService.appendCurrent("ACADEMIC_YEAR_UPDATED", "ACADEMIC_YEAR", year.getLabel(), before,
                Map.of("startsOn", year.getStartsOn().toString(), "endsOn", year.getEndsOn().toString()),
                null, null, null);
        return toYearView(year);
    }

    @Transactional
    public CycleNode createCycle(CycleRequest request) {
        Establishment establishment = establishments.findByCode(request.establishmentCode())
                .orElseThrow(() -> ApiException.notFound("Établissement " + request.establishmentCode()));
        if (cycles.findByEstablishmentCodeAndCode(request.establishmentCode(), request.code()).isPresent()) {
            throw ApiException.conflict("CYCLE_EXISTS", "Ce cycle existe déjà pour cet établissement.");
        }
        Cycle cycle = new Cycle();
        cycle.setEstablishment(establishment);
        cycle.setCode(request.code().trim());
        cycle.setLabel(request.label().trim());
        cycle.setActive(request.active() == null || request.active());
        cycles.save(cycle);
        auditService.appendCurrent("CYCLE_CREATED", "CYCLE", cycle.getCode(), null,
                Map.of("label", cycle.getLabel()), null, establishment.getCode(), null);
        return new CycleNode(cycle.getId(), cycle.getCode(), cycle.getLabel(), cycle.isActive(), List.of());
    }

    @Transactional
    public ProgrammeNode createProgramme(ProgrammeRequest request) {
        Cycle cycle = cycles.findByEstablishmentCodeAndCode(request.establishmentCode(), request.cycleCode())
                .orElseThrow(() -> ApiException.notFound("Cycle " + request.cycleCode()));
        Programme programme = new Programme();
        programme.setCycle(cycle);
        programme.setCode(request.code().trim());
        programme.setLabel(request.label().trim());
        programme.setActive(request.active() == null || request.active());
        programmes.save(programme);
        auditService.appendCurrent("PROGRAMME_CREATED", "PROGRAMME", programme.getCode(), null,
                Map.of("label", programme.getLabel()), null, request.establishmentCode(), null);
        return new ProgrammeNode(programme.getId(), programme.getCode(), programme.getLabel(), programme.isActive(),
                List.of(), List.of());
    }

    @Transactional
    public SpecialityView createSpeciality(SpecialityRequest request) {
        Programme programme = programmes.findByCycleEstablishmentCodeAndCode(
                        request.establishmentCode(), request.programmeCode())
                .orElseThrow(() -> ApiException.notFound("Filière " + request.programmeCode()));
        Speciality speciality = new Speciality();
        speciality.setProgramme(programme);
        speciality.setCode(request.code().trim());
        speciality.setLabel(request.label().trim());
        speciality.setActive(request.active() == null || request.active());
        specialities.save(speciality);
        auditService.appendCurrent("SPECIALITY_CREATED", "SPECIALITY", speciality.getCode(), null,
                Map.of("label", speciality.getLabel()), null, request.establishmentCode(), null);
        return new SpecialityView(speciality.getId(), speciality.getCode(), speciality.getLabel(),
                programme.getCode(), speciality.isActive());
    }

    @Transactional
    public LevelNode createLevel(LevelRequest request) {
        Programme programme = programmes.findByCycleEstablishmentCodeAndCode(
                        request.establishmentCode(), request.programmeCode())
                .orElseThrow(() -> ApiException.notFound("Filière " + request.programmeCode()));
        Level level = new Level();
        level.setProgramme(programme);
        level.setCode(request.code().trim());
        level.setLabel(request.label().trim());
        level.setOrderIndex(request.orderIndex());
        level.setActive(request.active() == null || request.active());
        levels.save(level);
        auditService.appendCurrent("LEVEL_CREATED", "LEVEL", level.getCode(), null,
                Map.of("label", level.getLabel()), null, request.establishmentCode(), null);
        return new LevelNode(level.getId(), level.getCode(), level.getLabel(), level.getOrderIndex(),
                level.isActive(), List.of());
    }

    @Transactional
    public ClassGroupView createClassGroup(ClassGroupRequest request) {
        Level level = levels.findByProgrammeCycleEstablishmentCodeOrderByOrderIndexAsc(request.establishmentCode())
                .stream().filter(item -> item.getCode().equals(request.levelCode())
                        && item.getProgramme().getCode().equals(request.programmeCode()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Niveau " + request.levelCode()));
        AcademicYear year = academicYears.findByLabel(request.academicYearLabel())
                .orElseThrow(() -> ApiException.notFound("Année " + request.academicYearLabel()));
        ClassGroup classGroup = new ClassGroup();
        classGroup.setLevel(level);
        classGroup.setAcademicYear(year);
        classGroup.setCode(request.code().trim());
        classGroup.setLabel(request.label().trim());
        classGroup.setActive(request.active() == null || request.active());
        classes.save(classGroup);
        auditService.appendCurrent("CLASS_CREATED", "CLASS", classGroup.getCode(), null,
                Map.of("label", classGroup.getLabel()), null, request.establishmentCode(), null);
        return toClassView(classGroup);
    }

    @Transactional
    public SemesterView createSemester(SemesterRequest request) {
        if (semesters.findAllByOrderByOrderIndexAsc().stream().anyMatch(item -> item.getCode().equals(request.code()))) {
            throw ApiException.conflict("SEMESTER_EXISTS", "Ce semestre existe déjà.");
        }
        Semester semester = new Semester();
        semester.setCode(request.code().trim());
        semester.setLabel(request.label().trim());
        semester.setOrderIndex(request.orderIndex());
        semesters.save(semester);
        auditService.appendCurrent("SEMESTER_CREATED", "SEMESTER", semester.getCode(), null,
                Map.of("label", semester.getLabel()), null, null, null);
        return toSemesterView(semester);
    }

    // ------------------------------------------------------------------- UEs

    @Transactional(readOnly = true)
    public List<UeView> listUes(String establishmentCode, String programmeCode) {
        List<Ue> result = programmeCode == null || programmeCode.isBlank()
                ? ues.findByEstablishmentCodeOrderByCodeAsc(establishmentCode)
                : ues.findByEstablishmentCodeAndProgrammeCodeOrderByCodeAsc(establishmentCode, programmeCode);
        return result.stream().map(this::toUeView).toList();
    }

    @Transactional
    public UeView createUe(UeRequest request) {
        Establishment establishment = establishments.findByCode(request.establishmentCode())
                .orElseThrow(() -> ApiException.notFound("Établissement " + request.establishmentCode()));
        if (ues.existsByEstablishmentCodeAndCode(request.establishmentCode(), request.code())) {
            throw ApiException.conflict("UE_EXISTS", "Cette UE existe déjà pour cet établissement.");
        }
        Semester semester = semesters.findAllByOrderByOrderIndexAsc().stream()
                .filter(item -> item.getCode().equals(request.semesterCode()))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Semestre " + request.semesterCode()));
        Programme programme = null;
        if (request.programmeCode() != null && !request.programmeCode().isBlank()) {
            programme = programmes.findByCycleEstablishmentCodeAndCode(
                            request.establishmentCode(), request.programmeCode())
                    .orElseThrow(() -> ApiException.notFound("Filière " + request.programmeCode()));
        }
        Ue ue = new Ue();
        ue.setEstablishment(establishment);
        ue.setProgramme(programme);
        ue.setCode(request.code().trim());
        ue.setLabel(request.label().trim());
        ue.setLevel(request.level());
        ue.setSemesterCode(semester.getCode());
        ue.setCredits(request.credits());
        ue.setActive(request.active() == null || request.active());
        ues.save(ue);
        auditService.appendCurrent("UE_CREATED", "UE", ue.getCode(), null,
                Map.of("label", ue.getLabel(), "credits", ue.getCredits()), null,
                establishment.getCode(), null);
        return toUeView(ue);
    }

    @Transactional
    public UeView updateUe(UUID id, UeRequest request) {
        Ue ue = ues.findById(id).orElseThrow(() -> ApiException.notFound("UE"));
        Map<String, Object> before = Map.of("label", ue.getLabel(), "credits", ue.getCredits(),
                "active", ue.isActive());
        if (request.label() != null && !request.label().isBlank()) {
            ue.setLabel(request.label().trim());
        }
        if (request.credits() != null) {
            ue.setCredits(request.credits());
        }
        if (request.active() != null) {
            ue.setActive(request.active());
        }
        if (request.level() > 0) {
            ue.setLevel(request.level());
        }
        ues.save(ue);
        auditService.appendCurrent("UE_UPDATED", "UE", ue.getCode(), before,
                Map.of("label", ue.getLabel(), "credits", ue.getCredits(), "active", ue.isActive()),
                null, ue.getEstablishment().getCode(), null);
        return toUeView(ue);
    }

    @Transactional(readOnly = true)
    public List<EcView> listEcs(UUID ueId) {
        return ecs.findByUeIdOrderByCodeAsc(ueId).stream()
                .map(ec -> new EcView(ec.getId(), ec.getCode(), ec.getLabel(), ec.getCredits(),
                        ec.getUe().getCode(), ec.isActive()))
                .toList();
    }

    @Transactional
    public EcView createEc(UUID ueId, EcRequest request) {
        Ue ue = ues.findById(ueId).orElseThrow(() -> ApiException.notFound("UE"));
        Ec ec = new Ec();
        ec.setUe(ue);
        ec.setCode(request.code().trim());
        ec.setLabel(request.label().trim());
        ec.setCredits(request.credits());
        ec.setActive(request.active() == null || request.active());
        ecs.save(ec);
        auditService.appendCurrent("EC_CREATED", "EC", ec.getCode(), null,
                Map.of("label", ec.getLabel(), "credits", ec.getCredits()), null,
                ue.getEstablishment().getCode(), null);
        return new EcView(ec.getId(), ec.getCode(), ec.getLabel(), ec.getCredits(), ue.getCode(), ec.isActive());
    }

    @Transactional(readOnly = true)
    public List<EvaluationView> listEvaluations(UUID ueId) {
        return evaluations.findByUeIdOrderByCodeAsc(ueId).stream()
                .map(evaluation -> new EvaluationView(evaluation.getId(), evaluation.getCode(),
                        evaluation.getLabel(), evaluation.getMaxScore(), evaluation.getWeight(),
                        evaluation.getType().getCode(), evaluation.getUe().getCode(), evaluation.isActive()))
                .toList();
    }

    @Transactional
    public EvaluationView createEvaluation(UUID ueId, EvaluationRequest request) {
        Ue ue = ues.findById(ueId).orElseThrow(() -> ApiException.notFound("UE"));
        EvaluationType type = evaluationTypes.findByCode(request.typeCode())
                .orElseThrow(() -> ApiException.notFound("Type d’évaluation " + request.typeCode()));
        Evaluation evaluation = new Evaluation();
        evaluation.setUe(ue);
        evaluation.setType(type);
        evaluation.setCode(request.code().trim());
        evaluation.setLabel(request.label().trim());
        evaluation.setMaxScore(request.maxScore());
        evaluation.setWeight(request.weight());
        evaluation.setActive(request.active() == null || request.active());
        evaluations.save(evaluation);
        auditService.appendCurrent("EVALUATION_CREATED", "EVALUATION", evaluation.getCode(), null,
                Map.of("label", evaluation.getLabel(), "weight", evaluation.getWeight()), null,
                ue.getEstablishment().getCode(), null);
        return new EvaluationView(evaluation.getId(), evaluation.getCode(), evaluation.getLabel(),
                evaluation.getMaxScore(), evaluation.getWeight(), type.getCode(), ue.getCode(), evaluation.isActive());
    }

    // -------------------------------------------------------------- students

    @Transactional(readOnly = true)
    public List<StudentView> listStudents(String establishmentCode) {
        return students.findByEstablishmentCodeAndActiveTrueOrderByLastNameAsc(establishmentCode).stream()
                .map(this::toStudentView).toList();
    }

    @Transactional
    public StudentView createStudent(StudentRequest request) {
        Establishment establishment = establishments.findByCode(request.establishmentCode())
                .orElseThrow(() -> ApiException.notFound("Établissement " + request.establishmentCode()));
        if (students.findByEstablishmentCodeAndMatricule(request.establishmentCode(), request.matricule()).isPresent()) {
            throw ApiException.conflict("STUDENT_EXISTS", "Ce matricule existe déjà pour cet établissement.");
        }
        Programme programme = null;
        if (request.programmeCode() != null && !request.programmeCode().isBlank()) {
            programme = programmes.findByCycleEstablishmentCodeAndCode(
                            request.establishmentCode(), request.programmeCode())
                    .orElseThrow(() -> ApiException.notFound("Filière " + request.programmeCode()));
        }
        Student student = new Student();
        student.setEstablishment(establishment);
        student.setProgramme(programme);
        student.setMatricule(request.matricule().trim());
        student.setFirstName(request.firstName().trim());
        student.setLastName(request.lastName().trim());
        student.setLevel(request.level());
        student.setActive(request.active() == null || request.active());
        students.save(student);
        auditService.appendCurrent("STUDENT_CREATED", "STUDENT", student.getMatricule(), null,
                Map.of("name", student.getFirstName() + " " + student.getLastName()), null,
                establishment.getCode(), null);
        return toStudentView(student);
    }

    // ---------------------------------------------------------------- helpers

    private EstablishmentView toEstablishmentView(Establishment establishment) {
        return new EstablishmentView(establishment.getId(), establishment.getCode(), establishment.getName(),
                establishment.getAccentColor(), establishment.isActive());
    }

    private AcademicYearView toYearView(AcademicYear year) {
        return new AcademicYearView(year.getId(), year.getLabel(), year.getStartsOn(), year.getEndsOn(),
                year.getStatus().name());
    }

    private SemesterView toSemesterView(Semester semester) {
        return new SemesterView(semester.getId(), semester.getCode(), semester.getLabel(), semester.getOrderIndex());
    }

    private EvaluationTypeView toEvaluationTypeView(EvaluationType type) {
        return new EvaluationTypeView(type.getId(), type.getCode(), type.getLabel(), type.getDefaultWeight(),
                type.isActive());
    }

    private ClassGroupView toClassView(ClassGroup classGroup) {
        return new ClassGroupView(classGroup.getId(), classGroup.getCode(), classGroup.getLabel(),
                classGroup.getLevel().getCode(), classGroup.getAcademicYear().getLabel(), classGroup.isActive());
    }

    private UeView toUeView(Ue ue) {
        return new UeView(ue.getId(), ue.getCode(), ue.getLabel(), ue.getLevel(), ue.getSemesterCode(),
                ue.getCredits(), ue.getProgramme() == null ? null : ue.getProgramme().getCode(),
                ue.getEstablishment().getCode(), ue.isActive(), ue.getVersion());
    }

    private StudentView toStudentView(Student student) {
        return new StudentView(student.getId(), student.getMatricule(), student.getFirstName(),
                student.getLastName(), student.getLevel(),
                student.getProgramme() == null ? null : student.getProgramme().getCode(),
                student.getEstablishment().getCode(), student.isActive());
    }

    /** Demo helper: deterministic list of the current open academic year. */
    @Transactional(readOnly = true)
    public AcademicYear currentYear() {
        return academicYears.findAllByOrderByStartsOnDesc().stream()
                .filter(year -> year.getStatus() == AcademicYearStatus.OPEN)
                .max(Comparator.comparing(AcademicYear::getStartsOn))
                .orElseGet(() -> academicYears.findAllByOrderByStartsOnDesc().stream().findFirst().orElse(null));
    }

    public boolean isDemoMode() {
        return demoMode;
    }

    public static BigDecimal decimal(String value) {
        return Objects.requireNonNull(value) == null ? null : new BigDecimal(value);
    }

    public LocalDate today() {
        return LocalDate.now();
    }
}
