package cm.sji.delibera.imports.web;

import cm.sji.delibera.imports.domain.ImportDataset;
import cm.sji.delibera.imports.service.ImportService;
import cm.sji.delibera.imports.web.ImportDtos.BatchDetail;
import cm.sji.delibera.imports.web.ImportDtos.BatchView;
import cm.sji.delibera.imports.web.ImportDtos.CommitRequest;
import cm.sji.delibera.imports.web.ImportDtos.MappingRequest;
import cm.sji.delibera.imports.web.ImportDtos.ValidateRequest;
import cm.sji.delibera.shared.api.PageResponse;
import cm.sji.delibera.shared.security.AuthorizationService;
import cm.sji.delibera.shared.security.Permissions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/imports")
@Tag(name = "Imports de paramétrage", description = "CSV/XLSX, mapping, contrôle qualité, rapport et validation")
public class ImportController {

    private final ImportService importService;
    private final AuthorizationService authorizationService;

    public ImportController(ImportService importService, AuthorizationService authorizationService) {
        this.importService = importService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    @Operation(summary = "Lister les imports visibles")
    public PageResponse<BatchView> list(
            @RequestParam(required = false) String establishmentCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        authorizationService.require(Permissions.IMPORT_READ);
        String scoped = authorizationService.scopedEstablishment(establishmentCode);
        return importService.list(scoped, page, Math.min(size, 100));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Déposer un fichier de paramétrage et analyser ses lignes")
    public BatchDetail upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam String establishmentCode,
            @RequestParam(defaultValue = "REFERENTIAL_UE") String dataset,
            @RequestParam(required = false) String academicYearLabel,
            @RequestParam(required = false) String sessionLabel
    ) {
        authorizationService.requireEstablishment(Permissions.IMPORT_WRITE, establishmentCode);
        return importService.upload(file, establishmentCode, dataset, academicYearLabel, sessionLabel);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un import et ses lignes")
    public BatchDetail detail(@PathVariable UUID id,
                              @RequestParam(defaultValue = "200") int rowLimit) {
        BatchDetail detail = importService.detail(id, rowLimit);
        authorizationService.requireEstablishment(Permissions.IMPORT_READ,
                detail.batch().establishmentCode());
        return detail;
    }

    @PatchMapping("/{id}/mapping")
    @Operation(summary = "Corriger le mapping des colonnes puis rejouer le contrôle")
    public BatchDetail mapping(@PathVariable UUID id, @Valid @RequestBody MappingRequest request) {
        BatchDetail detail = importService.detail(id, 0);
        authorizationService.requireEstablishment(Permissions.IMPORT_WRITE,
                detail.batch().establishmentCode());
        return importService.updateMapping(id, request.mapping());
    }

    @PostMapping("/{id}/validate")
    @Operation(summary = "Valider l'analyse : un import avec erreurs reste refusé")
    public BatchView validate(@PathVariable UUID id, @RequestBody(required = false) ValidateRequest request) {
        BatchDetail detail = importService.detail(id, 0);
        authorizationService.requireEstablishment(Permissions.IMPORT_VALIDATE,
                detail.batch().establishmentCode());
        return importService.validateBatch(id, request == null ? null : request.note());
    }

    @PostMapping("/{id}/commit")
    @Operation(summary = "Écrire les données au référentiel et figer l'import")
    public BatchView commit(@PathVariable UUID id, @RequestBody(required = false) CommitRequest request) {
        BatchDetail detail = importService.detail(id, 0);
        authorizationService.requireEstablishment(Permissions.IMPORT_VALIDATE,
                detail.batch().establishmentCode());
        return importService.commit(id, request == null ? null : request.note());
    }

    @GetMapping("/{id}/report")
    @Operation(summary = "Télécharger le rapport de contrôle CSV")
    public ResponseEntity<byte[]> report(@PathVariable UUID id) {
        BatchDetail detail = importService.detail(id, 0);
        authorizationService.requireEstablishment(Permissions.IMPORT_READ,
                detail.batch().establishmentCode());
        byte[] body = importService.report(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"rapport-import-" + id + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    @GetMapping("/template")
    @Operation(summary = "Télécharger un modèle CSV fictif pour un jeu de données")
    public ResponseEntity<byte[]> template(@RequestParam(defaultValue = "REFERENTIAL_UE") String dataset) {
        authorizationService.require(Permissions.IMPORT_READ);
        ImportDataset parsed;
        try {
            parsed = ImportDataset.valueOf(dataset.toUpperCase());
        } catch (IllegalArgumentException ex) {
            parsed = ImportDataset.REFERENTIAL_UE;
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"modele-" + parsed.name().toLowerCase() + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(importService.template(parsed));
    }
}
