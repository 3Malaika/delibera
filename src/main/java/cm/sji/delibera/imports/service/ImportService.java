package cm.sji.delibera.imports.service;

import cm.sji.delibera.academic.domain.Ec;
import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.academic.domain.Programme;
import cm.sji.delibera.academic.domain.Semester;
import cm.sji.delibera.academic.domain.Ue;
import cm.sji.delibera.academic.repo.EcRepository;
import cm.sji.delibera.academic.repo.EstablishmentRepository;
import cm.sji.delibera.academic.repo.ProgrammeRepository;
import cm.sji.delibera.academic.repo.SemesterRepository;
import cm.sji.delibera.academic.repo.UeRepository;
import cm.sji.delibera.audit.service.AuditService;
import cm.sji.delibera.identity.domain.Assignment;
import cm.sji.delibera.identity.domain.Role;
import cm.sji.delibera.identity.domain.User;
import cm.sji.delibera.identity.repo.AssignmentRepository;
import cm.sji.delibera.identity.repo.RoleRepository;
import cm.sji.delibera.identity.repo.UserRepository;
import cm.sji.delibera.imports.domain.ImportBatch;
import cm.sji.delibera.imports.domain.ImportDataset;
import cm.sji.delibera.imports.domain.ImportRow;
import cm.sji.delibera.imports.domain.ImportRowStatus;
import cm.sji.delibera.imports.domain.ImportStatus;
import cm.sji.delibera.imports.repo.ImportBatchRepository;
import cm.sji.delibera.imports.repo.ImportRowRepository;
import cm.sji.delibera.imports.web.ImportDtos.BatchDetail;
import cm.sji.delibera.imports.web.ImportDtos.BatchView;
import cm.sji.delibera.imports.web.ImportDtos.ColumnView;
import cm.sji.delibera.imports.web.ImportDtos.RowMessageView;
import cm.sji.delibera.imports.web.ImportDtos.RowView;
import cm.sji.delibera.shared.api.ApiException;
import cm.sji.delibera.shared.api.PageResponse;
import cm.sji.delibera.shared.util.Json;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * CSV/XLSX configuration imports (issue #5). The module imports referential
 * data only (UE/EC and assignments); grades stay out of this configuration
 * module. Nothing is written to the referential before an explicit commit.
 */
@Service
public class ImportService {

    public static final int MAX_ROWS = 5_000;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final List<FieldSpec> UE_FIELDS = List.of(
            new FieldSpec("ueCode", "Code UE", true, List.of("code ue", "codeue", "ue code", "code")),
            new FieldSpec("ueLabel", "Libellé UE", true, List.of("libelle ue", "libelleue", "intitule ue", "intitule", "label")),
            new FieldSpec("programmeCode", "Code filière", true, List.of("filiere", "code filiere", "programme", "code programme")),
            new FieldSpec("level", "Niveau", true, List.of("niveau", "niveau lmd", "annee", "annee d etude")),
            new FieldSpec("semesterCode", "Semestre", true, List.of("semestre", "code semestre", "s")),
            new FieldSpec("credits", "Crédits", true, List.of("credits", "credit", "ects")),
            new FieldSpec("ecCode", "Code EC", false, List.of("code ec", "ec", "element constitutif")),
            new FieldSpec("ecLabel", "Libellé EC", false, List.of("libelle ec", "intitule ec")),
            new FieldSpec("ecCredits", "Crédits EC", false, List.of("credits ec", "credit ec"))
    );

    private static final List<FieldSpec> ASSIGNMENT_FIELDS = List.of(
            new FieldSpec("email", "Courriel", true, List.of("email", "courriel", "adresse email", "mail")),
            new FieldSpec("roleCode", "Code rôle", true, List.of("role", "code role", "role code")),
            new FieldSpec("establishmentCode", "Code établissement", false, List.of("etablissement", "code etablissement")),
            new FieldSpec("validFrom", "Début de validité", false, List.of("debut", "date debut", "valide du")),
            new FieldSpec("validTo", "Fin de validité", false, List.of("fin", "date fin", "valide au")),
            new FieldSpec("motif", "Motif", false, List.of("motif", "commentaire", "justification"))
    );

    private final ImportBatchRepository batches;
    private final ImportRowRepository rows;
    private final EstablishmentRepository establishments;
    private final ProgrammeRepository programmes;
    private final SemesterRepository semesters;
    private final UeRepository ues;
    private final EcRepository ecs;
    private final UserRepository users;
    private final RoleRepository roles;
    private final AssignmentRepository assignments;
    private final AuditService auditService;

    public ImportService(
            ImportBatchRepository batches,
            ImportRowRepository rows,
            EstablishmentRepository establishments,
            ProgrammeRepository programmes,
            SemesterRepository semesters,
            UeRepository ues,
            EcRepository ecs,
            UserRepository users,
            RoleRepository roles,
            AssignmentRepository assignments,
            AuditService auditService
    ) {
        this.batches = batches;
        this.rows = rows;
        this.establishments = establishments;
        this.programmes = programmes;
        this.semesters = semesters;
        this.ues = ues;
        this.ecs = ecs;
        this.users = users;
        this.roles = roles;
        this.assignments = assignments;
        this.auditService = auditService;
    }

    // ------------------------------------------------------------------ upload

    @Transactional
    public BatchDetail upload(MultipartFile file, String establishmentCode, String datasetCode,
                              String academicYearLabel, String sessionLabel) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("EMPTY_FILE", "Aucun fichier reçu.");
        }
        Establishment establishment = establishments.findByCode(establishmentCode)
                .orElseThrow(() -> ApiException.notFound("Établissement " + establishmentCode));
        ImportDataset dataset = parseDataset(datasetCode);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (java.io.IOException ex) {
            throw ApiException.badRequest("INVALID_FILE", "Fichier illisible : " + ex.getMessage());
        }
        ParsedFile parsed = parseBytes(file.getOriginalFilename(), bytes);
        if (parsed.headers().isEmpty()) {
            throw ApiException.badRequest("EMPTY_FILE", "Le fichier ne contient aucune colonne exploitable.");
        }
        if (parsed.rows().size() > MAX_ROWS) {
            throw ApiException.badRequest("TOO_MANY_ROWS",
                    "Le fichier dépasse la limite de " + MAX_ROWS + " lignes.");
        }

        ImportBatch batch = new ImportBatch();
        batch.setFileName(Optional.ofNullable(file.getOriginalFilename()).orElse("import"));
        batch.setMimeType(file.getContentType());
        batch.setSizeBytes(file.getSize());
        batch.setSha256(Json.sha256(bytes));
        batch.setDataset(dataset);
        batch.setSessionLabel(sessionLabel == null || sessionLabel.isBlank() ? "SN" : sessionLabel);
        batch.setStatus(ImportStatus.UPLOADED);
        batch.setEstablishment(establishment);
        batch.setMappingAuto(true);
        batch.setHeadersJson(Json.canonical(parsed.headers()));
        batch.setCreatedBy(auditService.currentUserId());
        batch.setNote(academicYearLabel == null || academicYearLabel.isBlank()
                ? null : "Année de référence : " + academicYearLabel);
        Map<String, String> mapping = autoMapping(parsed.headers(), fields(dataset));
        batch.setMappingJson(writeJson(mapping));
        batches.save(batch);

        storeRows(batch, parsed, mapping);
        validate(batch);
        batches.save(batch);
        auditService.appendCurrent("IMPORT_UPLOADED", "IMPORT", batch.getId().toString(), null,
                Map.of("file", batch.getFileName(), "dataset", dataset.name(), "rows", batch.getRowsTotal()),
                null, establishment.getCode(), null);
        return detail(batch, 0);
    }

    // ---------------------------------------------------------------- mapping

    @Transactional
    public BatchDetail updateMapping(UUID batchId, Map<String, String> requested) {
        ImportBatch batch = require(batchId);
        if (batch.isFrozen() || batch.getStatus() == ImportStatus.COMMITTED) {
            throw ApiException.conflict("IMPORT_FROZEN",
                    "Un import validé est figé : déposez un nouveau fichier plutôt que de le modifier.");
        }
        Map<String, String> mapping = sanitizeMapping(batch, requested);
        batch.setMappingAuto(false);
        batch.setMappingJson(writeJson(mapping));
        List<String> headers = readJsonList(batch.getHeadersJson());
        List<ImportRow> existing = rows.findByBatchIdOrderByLineNumberAsc(batch.getId());
        for (ImportRow row : existing) {
            List<String> raw = readJsonList(row.getRawJson());
            Map<String, String> data = new LinkedHashMap<>();
            for (int index = 0; index < headers.size(); index++) {
                String field = mapping.get(headers.get(index));
                if (field != null) {
                    data.put(field, index < raw.size() ? trimmed(raw.get(index)) : "");
                }
            }
            row.setDataJson(writeJson(data));
        }
        rows.saveAll(existing);
        validate(batch);
        batches.save(batch);
        auditService.appendCurrent("IMPORT_MAPPING_UPDATED", "IMPORT", batchId.toString(), null,
                Map.of("mapping", mapping), null, batch.getEstablishment().getCode(), null);
        return detail(batch, 0);
    }

    // -------------------------------------------------------------- validation

    @Transactional
    public BatchView validateBatch(UUID batchId, String note) {
        ImportBatch batch = require(batchId);
        if (batch.getStatus() == ImportStatus.COMMITTED) {
            throw ApiException.conflict("IMPORT_FROZEN", "Un import validé est figé.");
        }
        validate(batch);
        batch.setStatus(batch.getRowsError() == 0 ? ImportStatus.VALIDATED : ImportStatus.FAILED);
        batch.setValidatedAt(Instant.now());
        if (note != null && !note.isBlank()) {
            batch.setNote(note);
        }
        batches.save(batch);
        auditService.appendCurrent("IMPORT_VALIDATED", "IMPORT", batchId.toString(), null,
                Map.of("rowsTotal", batch.getRowsTotal(), "errors", batch.getRowsError(),
                        "warnings", batch.getRowsWarning()), note,
                batch.getEstablishment().getCode(), null);
        return view(batch);
    }

    @Transactional
    public BatchView commit(UUID batchId, String note) {
        ImportBatch batch = require(batchId);
        if (batch.isFrozen() || batch.getStatus() == ImportStatus.COMMITTED) {
            throw ApiException.conflict("IMPORT_FROZEN", "Cet import a déjà été validé et figé.");
        }
        if (batch.getStatus() != ImportStatus.VALIDATED && batch.getRowsError() > 0) {
            throw ApiException.conflict("IMPORT_HAS_ERRORS",
                    "Corrigez les lignes en erreur avant de valider l'import.");
        }
        List<ImportRow> batchRows = rows.findByBatchIdOrderByLineNumberAsc(batchId);
        if (batchRows.isEmpty()) {
            throw ApiException.conflict("EMPTY_IMPORT", "Aucune ligne exploitable à valider.");
        }
        int created = 0;
        int updated = 0;
        for (ImportRow row : batchRows) {
            if (row.getStatus() == ImportRowStatus.ERROR) {
                throw ApiException.conflict("IMPORT_HAS_ERRORS",
                        "Ligne " + row.getLineNumber() + " en erreur : import interrompu.");
            }
            Map<String, String> data = readJsonMap(row.getDataJson());
            CommitOutcome outcome = batch.getDataset() == ImportDataset.REFERENTIAL_UE
                    ? commitUe(batch, data)
                    : commitAssignment(batch, data);
            if (outcome == CommitOutcome.CREATED) {
                created++;
            } else {
                updated++;
            }
        }
        batch.setRowsCreated(created);
        batch.setRowsUpdated(updated);
        batch.setStatus(ImportStatus.COMMITTED);
        batch.setCommittedAt(Instant.now());
        batch.setCommittedBy(auditService.currentUserId());
        batch.setFrozen(true);
        if (note != null && !note.isBlank()) {
            batch.setNote(note);
        }
        batches.save(batch);
        auditService.appendCurrent("IMPORT_COMMITTED", "IMPORT", batchId.toString(), null,
                Map.of("created", created, "updated", updated, "dataset", batch.getDataset().name()),
                note, batch.getEstablishment().getCode(), null);
        return view(batch);
    }

    private CommitOutcome commitUe(ImportBatch batch, Map<String, String> data) {
        String establishmentCode = batch.getEstablishment().getCode();
        String ueCode = trimmed(data.get("ueCode"));
        Optional<Ue> existing = ues.findByEstablishmentCodeAndCode(establishmentCode, ueCode);
        Ue ue = existing.orElseGet(Ue::new);
        boolean creating = existing.isEmpty();
        if (creating) {
            ue.setEstablishment(batch.getEstablishment());
        }
        Programme programme = programmes.findByCycleEstablishmentCodeAndCode(establishmentCode,
                        trimmed(data.get("programmeCode")))
                .orElseThrow(() -> ApiException.badRequest("UNKNOWN_PROGRAMME",
                        "Filière inconnue : " + data.get("programmeCode")));
        ue.setProgramme(programme);
        ue.setCode(ueCode);
        ue.setLabel(trimmed(data.get("ueLabel")));
        ue.setLevel(integer(data.get("level")));
        ue.setSemesterCode(trimmed(data.get("semesterCode")).toUpperCase(Locale.ROOT));
        ue.setCredits(decimal(data.get("credits")));
        ue.setActive(true);
        ues.save(ue);

        String ecCode = trimmed(data.get("ecCode"));
        if (!ecCode.isBlank()) {
            Ec ec = ecs.findByUeIdAndCode(ue.getId(), ecCode).orElseGet(Ec::new);
            ec.setUe(ue);
            ec.setCode(ecCode);
            String ecLabel = trimmed(data.get("ecLabel"));
            ec.setLabel(ecLabel.isBlank() ? ue.getLabel() + " — EC " + ecCode : ecLabel);
            BigDecimal ecCredits = data.get("ecCredits") == null || trimmed(data.get("ecCredits")).isBlank()
                    ? ue.getCredits() : decimal(data.get("ecCredits"));
            ec.setCredits(ecCredits);
            ec.setActive(true);
            ecs.save(ec);
        }
        return creating ? CommitOutcome.CREATED : CommitOutcome.UPDATED;
    }

    private CommitOutcome commitAssignment(ImportBatch batch, Map<String, String> data) {
        String email = trimmed(data.get("email"));
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.badRequest("UNKNOWN_USER", "Compte inconnu : " + email));
        Role role = roles.findByCode(trimmed(data.get("roleCode")).toUpperCase(Locale.ROOT))
                .orElseThrow(() -> ApiException.badRequest("UNKNOWN_ROLE",
                        "Rôle inconnu : " + data.get("roleCode")));
        String establishmentCode = trimmed(data.get("establishmentCode"));
        Establishment establishment = establishmentCode.isBlank() ? batch.getEstablishment()
                : establishments.findByCode(establishmentCode)
                .orElseThrow(() -> ApiException.badRequest("UNKNOWN_ESTABLISHMENT",
                        "Établissement inconnu : " + establishmentCode));
        Assignment assignment = new Assignment();
        assignment.setUser(user);
        assignment.setRole(role);
        assignment.setEstablishment(establishment);
        assignment.setValidFrom(date(data.get("validFrom"), Instant.now()));
        assignment.setValidTo(date(data.get("validTo"), null));
        assignment.setMotif(trimmed(data.get("motif")).isBlank()
                ? "Import de paramétrage " + batch.getFileName() : data.get("motif"));
        assignment.setActive(true);
        assignments.save(assignment);
        return CommitOutcome.CREATED;
    }

    // ----------------------------------------------------------------- queries

    @Transactional(readOnly = true)
    public PageResponse<BatchView> list(String establishmentCode, int page, int size) {
        List<ImportBatch> all = establishmentCode == null || establishmentCode.isBlank()
                ? batches.findAllByOrderByCreatedAtDesc()
                : batches.findByEstablishmentCodeOrderByCreatedAtDesc(establishmentCode);
        int from = Math.min(page * size, all.size());
        int to = Math.min(from + size, all.size());
        return PageResponse.of(all.subList(from, to).stream().map(this::view).toList(),
                all.size(), page, size);
    }

    @Transactional(readOnly = true)
    public BatchDetail detail(UUID batchId, int rowLimit) {
        return detail(require(batchId), rowLimit);
    }

    @Transactional(readOnly = true)
    public byte[] report(UUID batchId) {
        ImportBatch batch = require(batchId);
        List<ImportRow> batchRows = rows.findByBatchIdOrderByLineNumberAsc(batchId);
        List<FieldSpec> fields = fields(batch.getDataset());
        StringBuilder out = new StringBuilder();
        out.append("Ligne;Statut;Cle;Parent;Libelle;Messages");
        for (FieldSpec field : fields) {
            out.append(';').append(csv(field.label()));
        }
        out.append("\r\n");
        for (ImportRow row : batchRows) {
            Map<String, String> data = readJsonMap(row.getDataJson());
            out.append(row.getLineNumber()).append(';')
                    .append(row.getStatus()).append(';')
                    .append(csv(row.getEntityKey())).append(';')
                    .append(csv(row.getParentKey())).append(';')
                    .append(csv(row.getLabel())).append(';')
                    .append(csv(messagesText(row.getMessagesJson())));
            for (FieldSpec field : fields) {
                out.append(';').append(csv(data.get(field.key())));
            }
            out.append("\r\n");
        }
        byte[] body = out.toString().getBytes(StandardCharsets.UTF_8);
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] result = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, result, 0, bom.length);
        System.arraycopy(body, 0, result, bom.length, body.length);
        return result;
    }

    public byte[] template(ImportDataset dataset) {
        StringBuilder out = new StringBuilder();
        List<FieldSpec> fields = fields(dataset);
        out.append(fields.stream().map(FieldSpec::label).collect(Collectors.joining(";"))).append("\r\n");
        if (dataset == ImportDataset.REFERENTIAL_UE) {
            out.append("GI-L1-S1-UE1;Algorithmique et structures de donnees (demo);GI;1;S1;6;")
                    .append("GI-L1-S1-UE1-EC1;Algorithmique (demo);6\r\n");
            out.append("GI-L1-S1-UE2;Bases de donnees (demo);GI;1;S1;4;")
                    .append("GI-L1-S1-UE2-EC1;Bases de donnees (demo);4\r\n");
        } else {
            out.append("gestionnaire@sji.cm;ACADEMIC_MANAGER;SJI;2025-09-01;2026-07-31;")
                    .append("Affectation de demonstration\r\n");
            out.append("jury@sjm.cm;JURY_MEMBER;SJM;2025-09-01;;Affectation de demonstration\r\n");
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    // --------------------------------------------------------------- internals

    private BatchDetail detail(ImportBatch batch, int rowLimit) {
        List<ImportRow> batchRows = rows.findByBatchIdOrderByLineNumberAsc(batch.getId());
        List<RowView> views = batchRows.stream()
                .limit(rowLimit <= 0 ? Long.MAX_VALUE : rowLimit)
                .map(this::rowView)
                .toList();
        return new BatchDetail(view(batch), views);
    }

    private BatchView view(ImportBatch batch) {
        List<String> headers = readJsonList(batch.getHeadersJson());
        Map<String, String> mapping = readJsonMap(batch.getMappingJson());
        List<FieldSpec> fields = fields(batch.getDataset());
        List<String> missing = fields.stream()
                .filter(FieldSpec::required)
                .map(FieldSpec::key)
                .filter(key -> !mapping.containsValue(key))
                .toList();
        List<ColumnView> columns = new ArrayList<>();
        for (int index = 0; index < headers.size(); index++) {
            String header = headers.get(index);
            String field = mapping.get(header);
            FieldSpec spec = fields.stream().filter(item -> item.key().equals(field)).findFirst().orElse(null);
            columns.add(new ColumnView(header, index, spec == null ? null : field,
                    spec != null && spec.required(),
                    spec == null ? "unmapped" : batch.isMappingAuto() ? "auto" : "manual"));
        }
        return new BatchView(
                batch.getId(), batch.getFileName(), batch.getMimeType(), batch.getSizeBytes(),
                batch.getSha256(), batch.getDataset().name(), batch.getSessionLabel(),
                batch.getStatus().name(), batch.getEstablishment().getCode(), null,
                batch.isMappingAuto(), mapping, missing, columns,
                batch.getRowsTotal(), batch.getRowsValid(), batch.getRowsWarning(), batch.getRowsError(),
                batch.getCreatedBy(), batch.getCreatedAt(), batch.getValidatedAt(), batch.getCommittedAt(),
                batch.getCommittedBy(), batch.getRowsCreated(), batch.getRowsUpdated(), batch.isFrozen(),
                batch.getNote()
        );
    }

    private RowView rowView(ImportRow row) {
        return new RowView(row.getId(), row.getLineNumber(), row.getStatus().name(),
                row.getEntityKey(), row.getParentKey(), row.getLabel(),
                readJsonMap(row.getDataJson()), readMessages(row.getMessagesJson()));
    }

    private void storeRows(ImportBatch batch, ParsedFile parsed, Map<String, String> mapping) {
        List<ImportRow> created = new ArrayList<>();
        int line = 0;
        for (List<String> raw : parsed.rows()) {
            line++;
            Map<String, String> data = new LinkedHashMap<>();
            for (int index = 0; index < parsed.headers().size(); index++) {
                String field = mapping.get(parsed.headers().get(index));
                if (field == null) {
                    continue;
                }
                data.put(field, index < raw.size() ? trimmed(raw.get(index)) : "");
            }
            ImportRow row = new ImportRow();
            row.setBatch(batch);
            row.setLineNumber(line);
            row.setRawJson(Json.canonical(raw));
            row.setDataJson(Json.canonical(data));
            row.setStatus(ImportRowStatus.VALID);
            created.add(row);
        }
        rows.saveAll(created);
        batch.setRowsTotal(created.size());
        batch.setRowsValid(0);
        batch.setRowsWarning(0);
        batch.setRowsError(0);
        batch.setSummaryJson(Json.canonical(Map.of("mapping", mapping, "rows", created.size())));
    }

    private void validate(ImportBatch batch) {
        List<ImportRow> batchRows = rows.findByBatchIdOrderByLineNumberAsc(batch.getId());
        List<FieldSpec> fields = fields(batch.getDataset());
        Map<String, String> mapping = readJsonMap(batch.getMappingJson());
        Set<String> missing = fields.stream().filter(FieldSpec::required).map(FieldSpec::key)
                .filter(key -> !mapping.containsValue(key)).collect(Collectors.toSet());

        Map<String, Integer> firstLineByKey = new LinkedHashMap<>();
        Set<String> programmeCodes = programmes
                .findByCycleEstablishmentCodeOrderByCodeAsc(batch.getEstablishment().getCode()).stream()
                .map(Programme::getCode).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> semesterCodes = semesters.findAllByOrderByOrderIndexAsc().stream()
                .map(Semester::getCode).collect(Collectors.toCollection(LinkedHashSet::new));

        int valid = 0;
        int warning = 0;
        int error = 0;
        for (ImportRow row : batchRows) {
            Map<String, String> data = readJsonMap(row.getDataJson());
            List<RowMessageView> messages = new ArrayList<>();
            for (String field : missing) {
                messages.add(new RowMessageView("MISSING_COLUMN", "error", field,
                        "Colonne obligatoire non associée : " + label(fields, field)));
            }
            if (batch.getDataset() == ImportDataset.REFERENTIAL_UE) {
                validateUe(row, data, messages, firstLineByKey, programmeCodes, semesterCodes,
                        batch.getEstablishment().getCode());
                row.setEntityKey(blankToNull(data.get("ueCode")));
                row.setParentKey(blankToNull(data.get("programmeCode")));
                row.setLabel(blankToNull(data.get("ueLabel")));
            } else {
                validateAssignment(row, data, messages, firstLineByKey, batch.getEstablishment().getCode());
                row.setEntityKey(blankToNull(data.get("email")));
                row.setParentKey(blankToNull(data.get("roleCode")));
                row.setLabel(blankToNull(data.get("motif")));
            }
            boolean hasError = messages.stream().anyMatch(message -> "error".equals(message.level()));
            boolean hasWarning = messages.stream().anyMatch(message -> "warning".equals(message.level()));
            row.setStatus(hasError ? ImportRowStatus.ERROR
                    : hasWarning ? ImportRowStatus.WARNING : ImportRowStatus.VALID);
            row.setMessagesJson(messages.isEmpty() ? null : Json.canonical(messages));
            if (hasError) {
                error++;
            } else if (hasWarning) {
                warning++;
            } else {
                valid++;
            }
        }
        rows.saveAll(batchRows);
        batch.setRowsValid(valid);
        batch.setRowsWarning(warning);
        batch.setRowsError(error);
        batch.setMappingJson(writeJson(mapping));
    }

    private void validateUe(ImportRow row, Map<String, String> data, List<RowMessageView> messages,
                            Map<String, Integer> firstLineByKey, Set<String> programmeCodes,
                            Set<String> semesterCodes, String establishmentCode) {
        require(data, "ueCode", "Code UE", messages);
        require(data, "ueLabel", "Libellé UE", messages);
        require(data, "programmeCode", "Code filière", messages);
        require(data, "semesterCode", "Semestre", messages);
        require(data, "credits", "Crédits", messages);
        String level = trimmed(data.get("level"));
        if (level.isBlank()) {
            messages.add(new RowMessageView("REQUIRED_FIELD", "error", "level", "Le niveau est obligatoire."));
        } else {
            try {
                int parsed = Integer.parseInt(level);
                if (parsed < 1 || parsed > 8) {
                    messages.add(new RowMessageView("INVALID_LEVEL", "error", "level",
                            "Niveau hors bornes (1 à 8)."));
                }
            } catch (NumberFormatException ex) {
                messages.add(new RowMessageView("INVALID_LEVEL", "error", "level",
                        "Niveau non numérique : " + level));
            }
        }
        String programmeCode = trimmed(data.get("programmeCode"));
        if (!programmeCode.isBlank() && !programmeCodes.contains(programmeCode)) {
            messages.add(new RowMessageView("UNKNOWN_PROGRAMME", "error", "programmeCode",
                    "Filière inconnue dans cet établissement : " + programmeCode));
        }
        String semesterCode = trimmed(data.get("semesterCode")).toUpperCase(Locale.ROOT);
        if (!semesterCode.isBlank() && !semesterCodes.contains(semesterCode)) {
            messages.add(new RowMessageView("UNKNOWN_SEMESTER", "error", "semesterCode",
                    "Semestre inconnu : " + semesterCode));
        }
        BigDecimal credits = decimalOrNull(data.get("credits"));
        if (credits == null) {
            messages.add(new RowMessageView("INVALID_NUMBER", "error", "credits",
                    "Crédits non numériques : " + data.get("credits")));
        } else if (credits.signum() < 0 || credits.compareTo(new BigDecimal("60")) > 0) {
            messages.add(new RowMessageView("INVALID_CREDITS", "error", "credits",
                    "Crédits hors bornes (0 à 60)."));
        }
        String ecCode = trimmed(data.get("ecCode"));
        if (!ecCode.isBlank()) {
            if (trimmed(data.get("ecLabel")).isBlank()) {
                messages.add(new RowMessageView("EC_LABEL_MISSING", "warning", "ecLabel",
                        "Libellé EC absent : le libellé de l'UE sera utilisé."));
            }
            BigDecimal ecCredits = decimalOrNull(data.get("ecCredits"));
            if (!trimmed(data.get("ecCredits")).isBlank() && ecCredits == null) {
                messages.add(new RowMessageView("INVALID_NUMBER", "warning", "ecCredits",
                        "Crédits EC non numériques : les crédits de l'UE seront utilisés."));
            }
        }
        String ueCode = trimmed(data.get("ueCode"));
        if (!ueCode.isBlank()) {
            Integer previous = firstLineByKey.putIfAbsent(ueCode, row.getLineNumber());
            if (previous != null) {
                messages.add(new RowMessageView("DUPLICATE_IN_FILE", "error", "ueCode",
                        "Code UE déjà présent ligne " + previous + "."));
            }
            ues.findByEstablishmentCodeAndCode(establishmentCode, ueCode).ifPresent(existing ->
                    messages.add(new RowMessageView("EXISTING_UE", "warning", "ueCode",
                            "UE déjà existante : elle sera mise à jour à la validation.")));
        }
    }

    private void validateAssignment(ImportRow row, Map<String, String> data, List<RowMessageView> messages,
                                    Map<String, Integer> firstLineByKey, String defaultEstablishment) {
        require(data, "email", "Courriel", messages);
        require(data, "roleCode", "Code rôle", messages);
        String email = trimmed(data.get("email"));
        String roleCode = trimmed(data.get("roleCode")).toUpperCase(Locale.ROOT);
        String establishmentCode = trimmed(data.get("establishmentCode"));
        if (establishmentCode.isBlank()) {
            establishmentCode = defaultEstablishment;
        }
        String targetEstablishment = establishmentCode;
        if (!email.isBlank()) {
            Optional<User> user = users.findByEmailIgnoreCase(email);
            if (user.isEmpty()) {
                messages.add(new RowMessageView("UNKNOWN_USER", "error", "email",
                        "Aucun compte ne porte ce courriel."));
            } else {
                if (user.get().getStatus() != cm.sji.delibera.identity.domain.UserStatus.ACTIVE) {
                    messages.add(new RowMessageView("INACTIVE_USER", "error", "email",
                            "Ce compte est suspendu."));
                }
                if (!roleCode.isBlank() && roles.findByCode(roleCode).isPresent()
                        && establishments.findByCode(targetEstablishment).isPresent()) {
                    boolean duplicate = assignments.findByUserIdAndActiveTrue(user.get().getId()).stream()
                            .anyMatch(existing -> existing.getRole().getCode().equals(roleCode)
                                    && existing.getEstablishment() != null
                                    && existing.getEstablishment().getCode().equals(targetEstablishment));
                    if (duplicate) {
                        messages.add(new RowMessageView("DUPLICATE_ASSIGNMENT", "error", "roleCode",
                                "Affectation déjà active pour ce compte et cet établissement."));
                    }
                }
            }
        }
        if (!roleCode.isBlank() && roles.findByCode(roleCode).isEmpty()) {
            messages.add(new RowMessageView("UNKNOWN_ROLE", "error", "roleCode",
                    "Rôle inconnu : " + roleCode));
        }
        if (!establishmentCode.isBlank() && establishments.findByCode(establishmentCode).isEmpty()) {
            messages.add(new RowMessageView("UNKNOWN_ESTABLISHMENT", "error", "establishmentCode",
                    "Établissement inconnu : " + establishmentCode));
        }
        if (!email.isBlank() && !roleCode.isBlank()) {
            Integer previous = firstLineByKey.putIfAbsent(email + "|" + roleCode + "|" + targetEstablishment,
                    row.getLineNumber());
            if (previous != null) {
                messages.add(new RowMessageView("DUPLICATE_IN_FILE", "error", "email",
                        "Affectation déjà présente ligne " + previous + "."));
            }
        }
        for (String dateField : List.of("validFrom", "validTo")) {
            String value = trimmed(data.get(dateField));
            if (!value.isBlank()) {
                try {
                    LocalDate.parse(value);
                } catch (Exception ex) {
                    messages.add(new RowMessageView("INVALID_DATE", "error", dateField,
                            "Date invalide : utilisez AAAA-MM-JJ (" + value + ")."));
                }
            }
        }
    }

    private void require(Map<String, String> data, String field, String label, List<RowMessageView> messages) {
        if (trimmed(data.get(field)).isBlank()) {
            messages.add(new RowMessageView("REQUIRED_FIELD", "error", field,
                    label + " est obligatoire."));
        }
    }

    private ParsedFile parseBytes(String fileName, byte[] bytes) {
        String lower = Optional.ofNullable(fileName).orElse("import").toLowerCase(Locale.ROOT);
        List<List<String>> matrix = lower.endsWith(".xlsx") || lower.endsWith(".xls")
                ? readXlsx(bytes) : readCsv(bytes);
        if (matrix.isEmpty()) {
            return new ParsedFile(List.of(), List.of());
        }
        List<String> headers = matrix.get(0).stream()
                .map(value -> Optional.ofNullable(value).orElse("").trim())
                .collect(Collectors.toList());
        List<List<String>> data = matrix.subList(1, matrix.size()).stream()
                .filter(row -> row.stream().anyMatch(value -> value != null && !value.isBlank()))
                .collect(Collectors.toList());
        return new ParsedFile(headers, data);
    }

    private List<List<String>> readCsv(byte[] bytes) {
        String content = new String(bytes, StandardCharsets.UTF_8);
        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }
        char delimiter = detectDelimiter(content);
        try (CSVParser parser = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .build()
                .parse(new StringReader(content))) {
            List<List<String>> matrix = new ArrayList<>();
            for (CSVRecord record : parser) {
                List<String> row = new ArrayList<>();
                record.forEach(row::add);
                matrix.add(row);
            }
            return matrix;
        } catch (Exception ex) {
            throw ApiException.badRequest("INVALID_CSV", "CSV illisible : " + ex.getMessage());
        }
    }

    private char detectDelimiter(String content) {
        String first = content.lines().findFirst().orElse("");
        int semicolons = count(first, ';');
        int commas = count(first, ',');
        int tabs = count(first, '\t');
        if (tabs >= semicolons && tabs >= commas && tabs > 0) {
            return '\t';
        }
        return semicolons >= commas ? ';' : ',';
    }

    private int count(String value, char needle) {
        int total = 0;
        for (int index = 0; index < value.length(); index++) {
            if (value.charAt(index) == needle) {
                total++;
            }
        }
        return total;
    }

    private List<List<String>> readXlsx(byte[] bytes) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.FRANCE);
            List<List<String>> matrix = new ArrayList<>();
            for (int index = sheet.getFirstRowNum(); index <= sheet.getLastRowNum(); index++) {
                Row row = sheet.getRow(index);
                if (row == null) {
                    matrix.add(List.of());
                    continue;
                }
                List<String> values = new ArrayList<>();
                for (int cell = 0; cell < row.getLastCellNum(); cell++) {
                    values.add(formatter.formatCellValue(row.getCell(cell)));
                }
                matrix.add(values);
            }
            return matrix;
        } catch (Exception ex) {
            throw ApiException.badRequest("INVALID_XLSX", "Classeur illisible : " + ex.getMessage());
        }
    }

    private Map<String, String> autoMapping(List<String> headers, List<FieldSpec> fields) {
        Map<String, String> mapping = new LinkedHashMap<>();
        Set<String> used = new LinkedHashSet<>();
        for (String header : headers) {
            String normalized = normalize(header);
            if (normalized.isBlank()) {
                continue;
            }
            for (FieldSpec field : fields) {
                if (used.contains(field.key())) {
                    continue;
                }
                boolean match = field.aliases().stream().map(this::normalize).anyMatch(normalized::equals)
                        || normalize(field.label()).equals(normalized);
                if (match) {
                    mapping.put(header, field.key());
                    used.add(field.key());
                    break;
                }
            }
        }
        return mapping;
    }

    private Map<String, String> sanitizeMapping(ImportBatch batch, Map<String, String> requested) {
        List<String> headers = readJsonList(batch.getHeadersJson());
        Set<String> allowed = fields(batch.getDataset()).stream().map(FieldSpec::key)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, String> mapping = new LinkedHashMap<>();
        Set<String> used = new LinkedHashSet<>();
        if (requested != null) {
            for (Map.Entry<String, String> entry : requested.entrySet()) {
                String header = entry.getKey();
                String field = entry.getValue();
                if (!headers.contains(header) || field == null || field.isBlank()
                        || !allowed.contains(field) || !used.add(field)) {
                    continue;
                }
                mapping.put(header, field);
            }
        }
        return mapping;
    }

    private List<FieldSpec> fields(ImportDataset dataset) {
        return dataset == ImportDataset.REFERENTIAL_ASSIGNMENT ? ASSIGNMENT_FIELDS : UE_FIELDS;
    }

    private ImportDataset parseDataset(String value) {
        if (value == null || value.isBlank()) {
            return ImportDataset.REFERENTIAL_UE;
        }
        try {
            return ImportDataset.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("UNKNOWN_DATASET", "Jeu de données inconnu : " + value);
        }
    }

    private ImportBatch require(UUID batchId) {
        return batches.findById(batchId).orElseThrow(() -> ApiException.notFound("Import"));
    }

    private String label(List<FieldSpec> fields, String key) {
        return fields.stream().filter(field -> field.key().equals(key)).map(FieldSpec::label)
                .findFirst().orElse(key);
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return decomposed.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private String trimmed(String value) {
        return value == null ? "" : value.trim();
    }

    private String blankToNull(String value) {
        String trimmed = trimmed(value);
        return trimmed.isBlank() ? null : trimmed;
    }

    private int integer(String value) {
        try {
            return Integer.parseInt(trimmed(value));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private BigDecimal decimal(String value) {
        BigDecimal parsed = decimalOrNull(value);
        return parsed == null ? BigDecimal.ZERO : parsed;
    }

    private BigDecimal decimalOrNull(String value) {
        String cleaned = trimmed(value).replace(',', '.');
        if (cleaned.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Instant date(String value, Instant fallback) {
        String cleaned = trimmed(value);
        if (cleaned.isBlank()) {
            return fallback;
        }
        try {
            return LocalDate.parse(cleaned).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (Exception ex) {
            return fallback;
        }
    }

    private String csv(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(";") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    private String messagesText(String messagesJson) {
        return readMessages(messagesJson).stream()
                .map(message -> "[" + message.level() + "] " + message.message())
                .collect(Collectors.joining(" | "));
    }

    private List<RowMessageView> readMessages(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<List<RowMessageView>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private Map<String, String> readJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<LinkedHashMap<String, String>>() {
            });
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }

    private List<String> readJsonList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Sérialisation impossible", ex);
        }
    }

    private record FieldSpec(String key, String label, boolean required, List<String> aliases) {
    }

    private enum CommitOutcome {
        CREATED, UPDATED
    }

    private record ParsedFile(List<String> headers, List<List<String>> rows) {
    }
}
