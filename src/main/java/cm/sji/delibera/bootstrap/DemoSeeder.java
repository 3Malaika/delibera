package cm.sji.delibera.bootstrap;

import cm.sji.delibera.academic.domain.AcademicYear;
import cm.sji.delibera.academic.domain.AcademicYearStatus;
import cm.sji.delibera.academic.domain.ClassGroup;
import cm.sji.delibera.academic.domain.Cycle;
import cm.sji.delibera.academic.domain.DeliberationResult;
import cm.sji.delibera.academic.domain.DeliberationSession;
import cm.sji.delibera.academic.domain.Ec;
import cm.sji.delibera.academic.domain.Enrollment;
import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.academic.domain.EvaluationType;
import cm.sji.delibera.academic.domain.Level;
import cm.sji.delibera.academic.domain.Programme;
import cm.sji.delibera.academic.domain.Semester;
import cm.sji.delibera.academic.domain.SessionStatus;
import cm.sji.delibera.academic.domain.Speciality;
import cm.sji.delibera.academic.domain.Student;
import cm.sji.delibera.academic.domain.Ue;
import cm.sji.delibera.academic.repo.AcademicYearRepository;
import cm.sji.delibera.academic.repo.ClassGroupRepository;
import cm.sji.delibera.academic.repo.CycleRepository;
import cm.sji.delibera.academic.repo.DeliberationResultRepository;
import cm.sji.delibera.academic.repo.DeliberationSessionRepository;
import cm.sji.delibera.academic.repo.EcRepository;
import cm.sji.delibera.academic.repo.EnrollmentRepository;
import cm.sji.delibera.academic.repo.EstablishmentRepository;
import cm.sji.delibera.academic.repo.EvaluationTypeRepository;
import cm.sji.delibera.academic.repo.LevelRepository;
import cm.sji.delibera.academic.repo.ProgrammeRepository;
import cm.sji.delibera.academic.repo.SemesterRepository;
import cm.sji.delibera.academic.repo.SpecialityRepository;
import cm.sji.delibera.academic.repo.StudentRepository;
import cm.sji.delibera.academic.repo.UeRepository;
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
import cm.sji.delibera.rules.domain.RuleCondition;
import cm.sji.delibera.rules.domain.RuleDefinition;
import cm.sji.delibera.rules.domain.RuleStatus;
import cm.sji.delibera.rules.domain.RuleVersion;
import cm.sji.delibera.rules.repo.RuleDefinitionRepository;
import cm.sji.delibera.rules.repo.RuleVersionRepository;
import cm.sji.delibera.shared.security.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic fictional dataset for the demonstration environment.
 *
 * <p>Everything here is invented for the prototype: no real student, no real
 * grade and no official academic threshold. The seeder is gated by
 * {@code delibera.demo.enabled} and never runs in the production profile.</p>
 */
@Component
@ConditionalOnProperty(name = "delibera.demo.enabled", havingValue = "true", matchIfMissing = true)
public class DemoSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);

    private static final String DEMO_PASSWORD = "Delibera@2026";

    private final EstablishmentRepository establishments;
    private final AcademicYearRepository academicYears;
    private final SemesterRepository semesters;
    private final EvaluationTypeRepository evaluationTypes;
    private final CycleRepository cycles;
    private final ProgrammeRepository programmes;
    private final SpecialityRepository specialities;
    private final LevelRepository levels;
    private final ClassGroupRepository classes;
    private final UeRepository ues;
    private final EcRepository ecs;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final DeliberationSessionRepository sessions;
    private final DeliberationResultRepository results;
    private final PermissionRepository permissions;
    private final RoleRepository roles;
    private final UserRepository users;
    private final AssignmentRepository assignments;
    private final RuleDefinitionRepository rules;
    private final RuleVersionRepository ruleVersions;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final boolean demoEnabled;

    public DemoSeeder(
            EstablishmentRepository establishments,
            AcademicYearRepository academicYears,
            SemesterRepository semesters,
            EvaluationTypeRepository evaluationTypes,
            CycleRepository cycles,
            ProgrammeRepository programmes,
            SpecialityRepository specialities,
            LevelRepository levels,
            ClassGroupRepository classes,
            UeRepository ues,
            EcRepository ecs,
            StudentRepository students,
            EnrollmentRepository enrollments,
            DeliberationSessionRepository sessions,
            DeliberationResultRepository results,
            PermissionRepository permissions,
            RoleRepository roles,
            UserRepository users,
            AssignmentRepository assignments,
            RuleDefinitionRepository rules,
            RuleVersionRepository ruleVersions,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            @Value("${delibera.demo.enabled:true}") boolean demoEnabled
    ) {
        this.establishments = establishments;
        this.academicYears = academicYears;
        this.semesters = semesters;
        this.evaluationTypes = evaluationTypes;
        this.cycles = cycles;
        this.programmes = programmes;
        this.specialities = specialities;
        this.levels = levels;
        this.classes = classes;
        this.ues = ues;
        this.ecs = ecs;
        this.students = students;
        this.enrollments = enrollments;
        this.sessions = sessions;
        this.results = results;
        this.permissions = permissions;
        this.roles = roles;
        this.users = users;
        this.assignments = assignments;
        this.rules = rules;
        this.ruleVersions = ruleVersions;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.demoEnabled = demoEnabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!demoEnabled) {
            return;
        }
        if (establishments.count() > 0) {
            synchronizeDemoAccounts();
            log.info("Demo dataset already present; demonstration users and roles synchronized.");
            return;
        }
        log.info("Seeding deterministic fictional demonstration dataset...");

        Map<String, Permission> permissionByCode = seedPermissions();
        Map<String, Role> roleByCode = seedRoles(permissionByCode);

        AcademicYear year = seedAcademicYear();
        seedSemesters();
        seedEvaluationTypes();

        Establishment sji = seedEstablishment("SJI", "Saint Jean Ingénieur", "#005FB8");
        Establishment sjm = seedEstablishment("SJM", "Saint Jean School of Management", "#C62828");

        Programme sjiProgramme = seedAcademicChain(sji, "ING", "Cycle ingénieur", "GI",
                "Génie informatique", List.of("GL", "RS"));
        Programme sjmProgramme = seedAcademicChain(sjm, "MGT", "Cycle de management", "FC",
                "Finance-Comptabilité", List.of("AUD", "CTRL"));
        seedUes(sji, sjiProgramme);
        seedUes(sjm, sjmProgramme);

        List<Student> sjiStudents = seedStudents(sji, sjiProgramme, "SJI");
        List<Student> sjmStudents = seedStudents(sjm, sjmProgramme, "SJM");

        Map<String, User> userByKey = seedUsers();
        seedAssignments(userByKey, roleByCode, sji, sjm);

        RuleVersion sjiRule = seedRule(sji, "SJI-GI-L1-L2", "Génie informatique — passage L1 vers L2 (démonstration)",
                "GI", 1, 2, "2025-2026", userByKey.get("admin"));
        RuleVersion sjmRule = seedRule(sjm, "SJM-FC-L1-L2", "Finance-Comptabilité — passage L1 vers L2 (démonstration)",
                "FC", 1, 2, "2025-2026", userByKey.get("admin"));

        seedSession(sji, year, SessSpec.of("DELIB-SJI-2025-2026-SN", sjiStudents, sjiRule, userByKey.get("admin")));
        seedSession(sjm, year, SessSpec.of("DELIB-SJM-2025-2026-SN", sjmStudents, sjmRule, userByKey.get("admin")));

        auditService.append(AuditService.AuditEntry.of("DEMO_DATASET_SEEDED", "ENVIRONMENT", "demo"));
        log.info("Demo dataset ready: 2 establishments, {} users, {} students, 2 deliberation sessions.",
                userByKey.size(), sjiStudents.size() + sjmStudents.size());
    }

    // ------------------------------------------------------------- permissions

    private Map<String, Permission> seedPermissions() {
        Map<String, String[]> catalogue = new LinkedHashMap<>();
        catalogue.put(Permissions.USER_READ, new String[]{"Consulter les comptes", "Identité"});
        catalogue.put(Permissions.USER_WRITE, new String[]{"Créer, modifier, suspendre ou supprimer un compte", "Identité"});
        catalogue.put(Permissions.ROLE_READ, new String[]{"Consulter les rôles et permissions", "Identité"});
        catalogue.put(Permissions.ASSIGNMENT_READ, new String[]{"Consulter les affectations", "Identité"});
        catalogue.put(Permissions.ASSIGNMENT_WRITE, new String[]{"Créer ou désactiver une affectation", "Identité"});
        catalogue.put(Permissions.REFERENTIAL_READ, new String[]{"Consulter les référentiels", "Référentiels"});
        catalogue.put(Permissions.REFERENTIAL_WRITE, new String[]{"Modifier les référentiels", "Référentiels"});
        catalogue.put(Permissions.RULE_READ, new String[]{"Consulter les règles", "Règles"});
        catalogue.put(Permissions.RULE_WRITE, new String[]{"Créer ou modifier un brouillon de règle", "Règles"});
        catalogue.put(Permissions.RULE_SIMULATE, new String[]{"Lancer une simulation de règle", "Règles"});
        catalogue.put(Permissions.RULE_APPROVE, new String[]{"Approuver une version de règle", "Règles"});
        catalogue.put(Permissions.IMPORT_READ, new String[]{"Consulter les imports", "Imports"});
        catalogue.put(Permissions.IMPORT_WRITE, new String[]{"Déposer un import", "Imports"});
        catalogue.put(Permissions.IMPORT_VALIDATE, new String[]{"Valider et figer un import", "Imports"});
        catalogue.put(Permissions.AUDIT_READ, new String[]{"Consulter le journal d'audit", "Audit"});
        catalogue.put(Permissions.SESSION_READ, new String[]{"Consulter les sessions", "Délibération"});
        catalogue.put(Permissions.DOCUMENT_READ, new String[]{"Consulter ses documents publiés", "Documents"});
        catalogue.put(Permissions.SYNC_WRITE, new String[]{"Synchroniser une commande mobile", "Synchronisation"});

        Map<String, Permission> byCode = new LinkedHashMap<>();
        catalogue.forEach((code, meta) -> {
            Permission permission = permissions.findByCode(code).orElseGet(Permission::new);
            permission.setCode(code);
            permission.setLabel(meta[0]);
            permission.setCategory(meta[1]);
            permission.setDescription("Permission atomique " + code + " (jeu de démonstration).");
            byCode.put(code, permissions.save(permission));
        });
        return byCode;
    }

    private Map<String, Role> seedRoles(Map<String, Permission> permissionByCode) {
        Map<String, Set<String>> matrix = new LinkedHashMap<>();
        matrix.put("ADMIN", new LinkedHashSet<>(permissionByCode.keySet()));
        matrix.put("ACADEMIC_MANAGER", setOf(
                Permissions.USER_READ, Permissions.ROLE_READ, Permissions.ASSIGNMENT_READ,
                Permissions.REFERENTIAL_READ, Permissions.REFERENTIAL_WRITE,
                Permissions.RULE_READ, Permissions.RULE_WRITE, Permissions.RULE_SIMULATE,
                Permissions.IMPORT_READ, Permissions.IMPORT_WRITE, Permissions.IMPORT_VALIDATE,
                Permissions.SESSION_READ, Permissions.SYNC_WRITE
        ));
        matrix.put("JURY_PRESIDENT", setOf(
                Permissions.REFERENTIAL_READ, Permissions.RULE_READ, Permissions.RULE_APPROVE,
                Permissions.SESSION_READ, Permissions.IMPORT_READ, Permissions.AUDIT_READ
        ));
        matrix.put("JURY_MEMBER", setOf(
                Permissions.REFERENTIAL_READ, Permissions.RULE_READ, Permissions.SESSION_READ,
                Permissions.IMPORT_READ
        ));
        matrix.put("DIRECTION", setOf(
                Permissions.USER_READ, Permissions.ROLE_READ, Permissions.REFERENTIAL_READ,
                Permissions.RULE_READ, Permissions.SESSION_READ, Permissions.IMPORT_READ, Permissions.AUDIT_READ
        ));
        matrix.put("AUDITOR", setOf(
                Permissions.USER_READ, Permissions.ROLE_READ, Permissions.ASSIGNMENT_READ,
                Permissions.REFERENTIAL_READ, Permissions.RULE_READ, Permissions.SESSION_READ,
                Permissions.IMPORT_READ, Permissions.AUDIT_READ
        ));
        matrix.put("STUDENT", setOf(Permissions.DOCUMENT_READ));

        Map<String, String[]> labels = Map.of(
                "ADMIN", new String[]{"Administrateur technique", "Administration complète de la plateforme."},
                "ACADEMIC_MANAGER", new String[]{"Gestionnaire académique", "Prépare les référentiels, règles et imports."},
                "JURY_PRESIDENT", new String[]{"Président du jury", "Approuve les règles et préside la délibération."},
                "JURY_MEMBER", new String[]{"Membre du jury", "Consulte les dossiers et participe au jury."},
                "DIRECTION", new String[]{"Direction", "Supervision en lecture seule."},
                "AUDITOR", new String[]{"Auditeur / contrôleur", "Lecture seule, y compris le journal d'audit."},
                "STUDENT", new String[]{"Étudiant", "Consultation en lecture seule des documents publiés pour son dossier."}
        );

        Map<String, Role> byCode = new LinkedHashMap<>();
        matrix.forEach((code, permissionCodes) -> {
            Role role = roles.findByCode(code).orElseGet(Role::new);
            role.setCode(code);
            role.setLabel(labels.get(code)[0]);
            role.setDescription(labels.get(code)[1]);
            role.setSystemRole(true);
            role.setPermissions(permissionCodes.stream().map(permissionByCode::get)
                    .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
            byCode.put(code, roles.save(role));
        });
        return byCode;
    }

    private Set<String> setOf(String... values) {
        return new LinkedHashSet<>(List.of(values));
    }

    // ---------------------------------------------------------------- academic

    private AcademicYear seedAcademicYear() {
        AcademicYear archived = new AcademicYear();
        archived.setLabel("2024-2025");
        archived.setStartsOn(LocalDate.of(2024, 9, 1));
        archived.setEndsOn(LocalDate.of(2025, 7, 31));
        archived.setStatus(AcademicYearStatus.ARCHIVED);
        academicYears.save(archived);

        AcademicYear year = new AcademicYear();
        year.setLabel("2025-2026");
        year.setStartsOn(LocalDate.of(2025, 9, 1));
        year.setEndsOn(LocalDate.of(2026, 7, 31));
        year.setStatus(AcademicYearStatus.OPEN);
        return academicYears.save(year);
    }

    private void seedSemesters() {
        for (int index = 1; index <= 2; index++) {
            Semester semester = new Semester();
            semester.setCode("S" + index);
            semester.setLabel("Semestre " + index);
            semester.setOrderIndex(index);
            semesters.save(semester);
        }
    }

    private void seedEvaluationTypes() {
        evaluationType("CC", "Contrôle continu", "40.00");
        evaluationType("SN", "Session normale", "60.00");
        evaluationType("RAT", "Rattrapage", "100.00");
    }

    private void evaluationType(String code, String label, String weight) {
        EvaluationType type = new EvaluationType();
        type.setCode(code);
        type.setLabel(label);
        type.setDefaultWeight(new BigDecimal(weight));
        type.setActive(true);
        evaluationTypes.save(type);
    }

    private Establishment seedEstablishment(String code, String name, String accentColor) {
        Establishment establishment = new Establishment();
        establishment.setCode(code);
        establishment.setName(name);
        establishment.setAccentColor(accentColor);
        establishment.setActive(true);
        return establishments.save(establishment);
    }

    private Programme seedAcademicChain(Establishment establishment, String cycleCode, String cycleLabel,
                                        String programmeCode, String programmeLabel, List<String> specialityCodes) {
        Cycle cycle = new Cycle();
        cycle.setEstablishment(establishment);
        cycle.setCode(cycleCode);
        cycle.setLabel(cycleLabel);
        cycle.setActive(true);
        cycles.save(cycle);

        Programme programme = new Programme();
        programme.setCycle(cycle);
        programme.setCode(programmeCode);
        programme.setLabel(programmeLabel);
        programme.setActive(true);
        programmes.save(programme);

        for (int index = 0; index < specialityCodes.size(); index++) {
            Speciality speciality = new Speciality();
            speciality.setProgramme(programme);
            speciality.setCode(specialityCodes.get(index));
            speciality.setLabel(programmeLabel + " — spécialité " + (index + 1) + " (démonstration)");
            speciality.setActive(true);
            specialities.save(speciality);
        }

        AcademicYear year = academicYears.findByLabel("2025-2026").orElseThrow();
        for (int levelIndex = 1; levelIndex <= 3; levelIndex++) {
            Level level = new Level();
            level.setProgramme(programme);
            level.setCode("L" + levelIndex);
            level.setLabel("Niveau " + levelIndex);
            level.setOrderIndex(levelIndex);
            level.setActive(true);
            levels.save(level);

            ClassGroup classGroup = new ClassGroup();
            classGroup.setLevel(level);
            classGroup.setAcademicYear(year);
            classGroup.setCode(programmeCode + "-L" + levelIndex + "-A");
            classGroup.setLabel(programmeLabel + " — niveau " + levelIndex + " — groupe A");
            classGroup.setActive(true);
            classes.save(classGroup);
        }
        return programme;
    }

    private void seedUes(Establishment establishment, Programme programme) {
        for (int level = 1; level <= 3; level++) {
            for (int semester = 1; semester <= 2; semester++) {
                for (int unit = 1; unit <= 2; unit++) {
                    String code = programme.getCode() + "-L" + level + "-S" + semester + "-UE" + unit;
                    Ue ue = new Ue();
                    ue.setEstablishment(establishment);
                    ue.setProgramme(programme);
                    ue.setCode(code);
                    ue.setLabel("Unité d'enseignement " + unit + " — " + programme.getLabel()
                            + " — L" + level + " S" + semester + " (démonstration)");
                    ue.setLevel(level);
                    ue.setSemesterCode("S" + semester);
                    ue.setCredits(new BigDecimal(unit == 1 ? "6.00" : "4.00"));
                    ue.setActive(true);
                    ues.save(ue);

                    Ec ec = new Ec();
                    ec.setUe(ue);
                    ec.setCode(code + "-EC1");
                    ec.setLabel("Élément constitutif 1 de " + code + " (démonstration)");
                    ec.setCredits(ue.getCredits());
                    ec.setActive(true);
                    ecs.save(ec);
                }
            }
        }
    }

    private List<Student> seedStudents(Establishment establishment, Programme programme, String prefix) {
        String[] firstNames = {"Aminatou", "Boris", "Chantal", "Dimitri", "Estelle", "Franck",
                "Grâce", "Hervé", "Inès", "Joël", "Kevine", "Landry"};
        String[] lastNames = {"Abena", "Biya", "Choupo", "Djeukam", "Ewane", "Fotso",
                "Gouet", "Hamidou", "Ikome", "Jembe", "Kamga", "Lobe"};
        List<Student> created = new ArrayList<>();
        AcademicYear year = academicYears.findByLabel("2025-2026").orElseThrow();
        int counter = 0;
        for (int level = 1; level <= 3; level++) {
            for (int position = 0; position < 4; position++) {
                int index = (level - 1) * 4 + position;
                Student student = new Student();
                student.setEstablishment(establishment);
                student.setProgramme(programme);
                student.setMatricule(prefix + "-2025-" + String.format("%04d", ++counter));
                student.setFirstName(firstNames[index]);
                student.setLastName(lastNames[index]);
                student.setLevel(level);
                student.setActive(true);
                students.save(student);
                created.add(student);

                Enrollment enrollment = new Enrollment();
                enrollment.setStudent(student);
                enrollment.setAcademicYear(year);
                enrollment.setProgramme(programme);
                enrollment.setLevel(level);
                enrollment.setStatus("REGULAR");
                enrollments.save(enrollment);
            }
        }
        return created;
    }

    // ------------------------------------------------------------------- users

    private Map<String, User> seedUsers() {
        String passwordHash = passwordEncoder.encode(DEMO_PASSWORD);
        Map<String, User> byKey = new LinkedHashMap<>();
        byKey.put("admin", seedUser("admin@delibera.cm", "Administrateur Delibera", passwordHash));
        byKey.put("managerSji", seedUser("gestionnaire@sji.cm", "Awa Gestionnaire SJI", passwordHash));
        byKey.put("presidentSji", seedUser("president@sji.cm", "Paul Président SJI", passwordHash));
        byKey.put("jurySji", seedUser("jury@sji.cm", "Mireille Membre Jury SJI", passwordHash));
        byKey.put("auditorSji", seedUser("auditeur@sji.cm", "Serge Auditeur SJI", passwordHash));
        byKey.put("directionSji", seedUser("direction@sji.cm", "Claire Direction SJI", passwordHash));
        byKey.put("managerSjm", seedUser("gestionnaire@sjm.cm", "Benoît Gestionnaire SJM", passwordHash));
        byKey.put("presidentSjm", seedUser("president@sjm.cm", "Jean Président SJM", passwordHash));
        byKey.put("jurySjm", seedUser("jury@sjm.cm", "Mireille Membre Jury SJM", passwordHash));
        byKey.put("directionSjm", seedUser("direction@sjm.cm", "Claire Direction SJM", passwordHash));
        byKey.put("auditorSjm", seedUser("auditeur@sjm.cm", "Nadia Auditrice SJM", passwordHash));
        byKey.put("studentSji", seedUser("etudiant.demo@sji.cm", "Étudiant démonstration SJI",
                passwordHash, "2223i148"));
        byKey.put("studentSjm", seedUser("etudiant.demo@sjm.cm", "Étudiant démonstration SJM",
                passwordHash, "2223m148"));
        return byKey;
    }

    private User seedUser(String email, String displayName, String passwordHash) {
        return seedUser(email, displayName, passwordHash, null);
    }

    private User seedUser(String email, String displayName, String passwordHash, String studentMatricule) {
        User user = new User();
        user.setEmail(email);
        user.setDisplayName(displayName);
        user.setStudentMatricule(studentMatricule);
        user.setStatus(UserStatus.ACTIVE);
        user.setMfaEnabled(false);
        user.setPasswordHash(passwordHash);
        return users.save(user);
    }

    private void seedAssignments(Map<String, User> userByKey, Map<String, Role> roleByCode,
                                 Establishment sji, Establishment sjm) {
        assignment(userByKey.get("admin"), roleByCode.get("ADMIN"), null);
        assignment(userByKey.get("managerSji"), roleByCode.get("ACADEMIC_MANAGER"), sji);
        assignment(userByKey.get("presidentSji"), roleByCode.get("JURY_PRESIDENT"), sji);
        assignment(userByKey.get("jurySji"), roleByCode.get("JURY_MEMBER"), sji);
        assignment(userByKey.get("auditorSji"), roleByCode.get("AUDITOR"), sji);
        assignment(userByKey.get("directionSji"), roleByCode.get("DIRECTION"), sji);
        assignment(userByKey.get("managerSjm"), roleByCode.get("ACADEMIC_MANAGER"), sjm);
        assignment(userByKey.get("presidentSjm"), roleByCode.get("JURY_PRESIDENT"), sjm);
        assignment(userByKey.get("jurySjm"), roleByCode.get("JURY_MEMBER"), sjm);
        assignment(userByKey.get("directionSjm"), roleByCode.get("DIRECTION"), sjm);
        assignment(userByKey.get("auditorSjm"), roleByCode.get("AUDITOR"), sjm);
        assignment(userByKey.get("studentSji"), roleByCode.get("STUDENT"), sji);
        assignment(userByKey.get("studentSjm"), roleByCode.get("STUDENT"), sjm);
    }

    private void synchronizeDemoAccounts() {
        Map<String, Permission> permissionByCode = seedPermissions();
        seedRoles(permissionByCode);

        Establishment sji = ensureEstablishment("SJI", "Saint Jean Ingénieur", "#005FB8");
        Establishment sjm = ensureEstablishment("SJM", "Saint Jean School of Management", "#C62828");

        ensureDemoAccount("admin@delibera.cm", "Administrateur Delibera", "ADMIN", null, null);
        ensureDemoAccount("gestionnaire@sji.cm", "Awa Gestionnaire SJI", "ACADEMIC_MANAGER", sji, null);
        ensureDemoAccount("president@sji.cm", "Paul Président SJI", "JURY_PRESIDENT", sji, null);
        ensureDemoAccount("jury@sji.cm", "Mireille Membre Jury SJI", "JURY_MEMBER", sji, null);
        ensureDemoAccount("auditeur@sji.cm", "Serge Auditeur SJI", "AUDITOR", sji, null);
        ensureDemoAccount("direction@sji.cm", "Claire Direction SJI", "DIRECTION", sji, null);
        ensureDemoAccount("etudiant.demo@sji.cm", "Étudiant démonstration SJI", "STUDENT", sji, "2223i148");
        ensureDemoAccount("gestionnaire@sjm.cm", "Benoît Gestionnaire SJM", "ACADEMIC_MANAGER", sjm, null);
        ensureDemoAccount("president@sjm.cm", "Jean Président SJM", "JURY_PRESIDENT", sjm, null);
        ensureDemoAccount("jury@sjm.cm", "Mireille Membre Jury SJM", "JURY_MEMBER", sjm, null);
        ensureDemoAccount("direction@sjm.cm", "Claire Direction SJM", "DIRECTION", sjm, null);
        ensureDemoAccount("auditeur@sjm.cm", "Nadia Auditrice SJM", "AUDITOR", sjm, null);
        ensureDemoAccount("etudiant.demo@sjm.cm", "Étudiant démonstration SJM", "STUDENT", sjm, "2223m148");
    }

    private Establishment ensureEstablishment(String code, String name, String accentColor) {
        return establishments.findByCode(code).map(establishment -> {
            if (!accentColor.equalsIgnoreCase(establishment.getAccentColor())) {
                establishment.setAccentColor(accentColor);
                return establishments.save(establishment);
            }
            return establishment;
        }).orElseGet(() -> {
            Establishment created = new Establishment();
            created.setCode(code);
            created.setName(name);
            created.setAccentColor(accentColor);
            created.setActive(true);
            return establishments.save(created);
        });
    }

    private void ensureDemoAccount(String email, String displayName, String roleCode,
                                   Establishment establishment, String studentMatricule) {
        User user = users.findByEmailIgnoreCase(email)
                .orElseGet(() -> seedUser(email, displayName, passwordEncoder.encode(DEMO_PASSWORD), studentMatricule));
        if (user.getStatus() == UserStatus.DELETED) {
            return;
        }
        boolean userChanged = false;
        if (studentMatricule != null && !studentMatricule.equals(user.getStudentMatricule())) {
            user.setStudentMatricule(studentMatricule);
            userChanged = true;
        }
        if (user.getPasswordHash() == null) {
            user.setPasswordHash(passwordEncoder.encode(DEMO_PASSWORD));
            userChanged = true;
        }
        if (userChanged) {
            user = users.save(user);
        }
        Role role = roles.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Demo role is missing: " + roleCode));
        Instant now = Instant.now();
        boolean assigned = assignments.findByUserIdAndActiveTrue(user.getId()).stream()
                .anyMatch(existing -> existing.getRole().getCode().equals(roleCode)
                        && java.util.Objects.equals(
                                existing.getEstablishment() == null ? null : existing.getEstablishment().getCode(),
                                establishment == null ? null : establishment.getCode())
                        && (existing.getValidFrom() == null || !existing.getValidFrom().isAfter(now))
                        && (existing.getValidTo() == null || !existing.getValidTo().isBefore(now)));
        if (!assigned) {
            assignment(user, role, establishment);
        }
    }

    private void assignment(User user, Role role, Establishment establishment) {
        Assignment assignment = new Assignment();
        assignment.setUser(user);
        assignment.setRole(role);
        assignment.setEstablishment(establishment);
        assignment.setValidFrom(Instant.now().minusSeconds(86_400));
        assignment.setActive(true);
        assignment.setMotif("Affectation de démonstration");
        assignments.save(assignment);
    }

    // ------------------------------------------------------------------- rules

    private RuleVersion seedRule(Establishment establishment, String key, String label, String programmeCode,
                                  int fromLevel, int toLevel, String yearLabel, User approver) {
        RuleDefinition definition = new RuleDefinition();
        definition.setKey(key);
        definition.setEstablishment(establishment);
        definition.setLabel(label);
        definition.setProgrammeCode(programmeCode);
        definition.setFromLevel(fromLevel);
        definition.setToLevel(toLevel);
        definition.setAcademicYearLabel(yearLabel);
        definition.setCreatedBy(approver.getId());
        rules.save(definition);

        RuleVersion active = new RuleVersion();
        active.setRule(definition);
        active.setVersionNumber(1);
        active.setStatus(RuleStatus.ACTIVE);
        active.setEffectiveFrom(LocalDate.of(2025, 9, 1));
        active.setEffectiveTo(LocalDate.of(2026, 7, 31));
        active.setSimulation(false);
        active.setJustification("Version de démonstration. Valeurs fictives, aucune valeur officielle.");
        active.setCreatedBy(approver.getId());
        active.setApprovedBy(approver.getId());
        active.setApprovedAt(Instant.now().minusSeconds(86_400));
        active.setActivatedAt(Instant.now().minusSeconds(86_000));
        active.setFrozen(true);
        addCondition(active, "ANNUAL_CREDITS", ">=", "45", 1, "Crédits annuels (valeur fictive de démonstration)");
        addCondition(active, "AVERAGE", ">=", "10", 2, "Moyenne générale (valeur fictive de démonstration)");
        ruleVersions.save(active);

        RuleVersion simulation = new RuleVersion();
        simulation.setRule(definition);
        simulation.setVersionNumber(2);
        simulation.setStatus(RuleStatus.DRAFT);
        simulation.setEffectiveFrom(LocalDate.of(2026, 9, 1));
        simulation.setEffectiveTo(LocalDate.of(2027, 7, 31));
        simulation.setSimulation(true);
        simulation.setJustification("Brouillon de simulation. Aucune décision officielle ne peut en découler.");
        simulation.setCreatedBy(approver.getId());
        simulation.setFrozen(false);
        addCondition(simulation, "ANNUAL_CREDITS", ">=", "50", 1, "Crédits annuels simulés (démonstration)");
        addCondition(simulation, "AVERAGE", ">=", "11", 2, "Moyenne générale simulée (démonstration)");
        ruleVersions.save(simulation);

        return active;
    }

    private void addCondition(RuleVersion version, String kind, String operator, String value, int order, String label) {
        RuleCondition condition = new RuleCondition();
        condition.setRuleVersion(version);
        condition.setGroupCode("normal");
        condition.setKind(kind);
        condition.setOperator(operator);
        condition.setValue(new BigDecimal(value));
        condition.setLabel(label);
        condition.setSortOrder(order);
        version.getConditions().add(condition);
    }

    // ----------------------------------------------------------------- session

    private record SessSpec(String code, List<Student> students, RuleVersion rule, User creator) {
        static SessSpec of(String code, List<Student> students, RuleVersion rule, User creator) {
            return new SessSpec(code, students, rule, creator);
        }
    }

    private void seedSession(Establishment establishment, AcademicYear year, SessSpec spec) {
        DeliberationSession session = new DeliberationSession();
        session.setCode(spec.code());
        session.setAcademicYear(year);
        session.setEstablishment(establishment);
        session.setStatus(SessionStatus.OPEN);
        session.setCreatedBy(spec.creator().getId());
        session.setOpenedAt(Instant.now().minusSeconds(3_600));
        sessions.save(session);

        int index = 0;
        for (Student student : spec.students()) {
            index++;
            DeliberationResult result = new DeliberationResult();
            result.setSession(session);
            result.setStudent(student);
            BigDecimal annual = new BigDecimal(30 + (index * 7) % 31);
            BigDecimal average = new BigDecimal(8 + (index % 7)).setScale(3, java.math.RoundingMode.HALF_UP);
            result.setAnnualCredits(annual);
            result.setCumulativeCredits(annual);
            result.setAverage(average);
            result.setAppliedRuleKey(spec.rule().getRule().getKey());
            result.setAppliedRuleId(spec.rule().getRule().getId());
            result.setAppliedRuleVersion(spec.rule().getVersionNumber());
            result.setProposedDecision(annual.compareTo(new BigDecimal("45")) >= 0
                    && average.compareTo(new BigDecimal("10")) >= 0 ? "PASSAGE_PROPOSE" : "REVUE_REQUISE");
            result.setComputedAt(Instant.now().minusSeconds(1_800));
            results.save(result);
        }
    }
}
