package cm.sji.delibera.imports.domain;

import cm.sji.delibera.academic.domain.AcademicYear;
import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "import_batch")
public class ImportBatch extends BaseEntity {

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "mime_type")
    private String mimeType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "dataset", nullable = false, length = 48)
    private ImportDataset dataset;

    @Column(name = "session_label", length = 24)
    private String sessionLabel = "SN";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private ImportStatus status = ImportStatus.UPLOADED;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "academic_year_id")
    private AcademicYear academicYear;

    @Column(name = "mapping_json", columnDefinition = "text")
    private String mappingJson;

    @Column(name = "headers_json", columnDefinition = "text")
    private String headersJson;

    @Column(name = "mapping_auto", nullable = false)
    private boolean mappingAuto = true;

    @Column(name = "summary_json", columnDefinition = "text")
    private String summaryJson;

    @Column(name = "rows_total", nullable = false)
    private int rowsTotal;

    @Column(name = "rows_valid", nullable = false)
    private int rowsValid;

    @Column(name = "rows_warning", nullable = false)
    private int rowsWarning;

    @Column(name = "rows_error", nullable = false)
    private int rowsError;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "validated_at")
    private Instant validatedAt;

    @Column(name = "committed_at")
    private Instant committedAt;

    @Column(name = "committed_by")
    private UUID committedBy;

    @Column(name = "rows_created", nullable = false)
    private int rowsCreated;

    @Column(name = "rows_updated", nullable = false)
    private int rowsUpdated;

    /** A committed import is frozen and kept for traceability, never deleted. */
    @Column(name = "frozen", nullable = false)
    private boolean frozen;

    @Column(name = "note", columnDefinition = "text")
    private String note;

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public void setSha256(String sha256) {
        this.sha256 = sha256;
    }

    public ImportDataset getDataset() {
        return dataset;
    }

    public void setDataset(ImportDataset dataset) {
        this.dataset = dataset;
    }

    public String getSessionLabel() {
        return sessionLabel;
    }

    public void setSessionLabel(String sessionLabel) {
        this.sessionLabel = sessionLabel;
    }

    public ImportStatus getStatus() {
        return status;
    }

    public void setStatus(ImportStatus status) {
        this.status = status;
    }

    public Establishment getEstablishment() {
        return establishment;
    }

    public void setEstablishment(Establishment establishment) {
        this.establishment = establishment;
    }

    public AcademicYear getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(AcademicYear academicYear) {
        this.academicYear = academicYear;
    }

    public String getMappingJson() {
        return mappingJson;
    }

    public void setMappingJson(String mappingJson) {
        this.mappingJson = mappingJson;
    }

    public String getHeadersJson() {
        return headersJson;
    }

    public void setHeadersJson(String headersJson) {
        this.headersJson = headersJson;
    }

    public boolean isMappingAuto() {
        return mappingAuto;
    }

    public void setMappingAuto(boolean mappingAuto) {
        this.mappingAuto = mappingAuto;
    }

    public String getSummaryJson() {
        return summaryJson;
    }

    public void setSummaryJson(String summaryJson) {
        this.summaryJson = summaryJson;
    }

    public int getRowsTotal() {
        return rowsTotal;
    }

    public void setRowsTotal(int rowsTotal) {
        this.rowsTotal = rowsTotal;
    }

    public int getRowsValid() {
        return rowsValid;
    }

    public void setRowsValid(int rowsValid) {
        this.rowsValid = rowsValid;
    }

    public int getRowsWarning() {
        return rowsWarning;
    }

    public void setRowsWarning(int rowsWarning) {
        this.rowsWarning = rowsWarning;
    }

    public int getRowsError() {
        return rowsError;
    }

    public void setRowsError(int rowsError) {
        this.rowsError = rowsError;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }

    public void setValidatedAt(Instant validatedAt) {
        this.validatedAt = validatedAt;
    }

    public Instant getCommittedAt() {
        return committedAt;
    }

    public void setCommittedAt(Instant committedAt) {
        this.committedAt = committedAt;
    }

    public UUID getCommittedBy() {
        return committedBy;
    }

    public void setCommittedBy(UUID committedBy) {
        this.committedBy = committedBy;
    }

    public int getRowsCreated() {
        return rowsCreated;
    }

    public void setRowsCreated(int rowsCreated) {
        this.rowsCreated = rowsCreated;
    }

    public int getRowsUpdated() {
        return rowsUpdated;
    }

    public void setRowsUpdated(int rowsUpdated) {
        this.rowsUpdated = rowsUpdated;
    }

    public boolean isFrozen() {
        return frozen;
    }

    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
