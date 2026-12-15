package cm.sji.delibera.imports.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ImportDtos {

    private ImportDtos() {
    }

    public record ColumnView(
            String header,
            int index,
            String field,
            boolean required,
            String confidence
    ) {
    }

    public record RowMessageView(
            String code,
            String level,
            String field,
            String message
    ) {
    }

    public record RowView(
            UUID id,
            int lineNumber,
            String status,
            String entityKey,
            String parentKey,
            String label,
            Map<String, String> data,
            List<RowMessageView> messages
    ) {
    }

    public record BatchView(
            UUID id,
            String fileName,
            String mimeType,
            long sizeBytes,
            String sha256,
            String dataset,
            String sessionLabel,
            String status,
            String establishmentCode,
            String academicYearLabel,
            boolean mappingAuto,
            Map<String, String> mapping,
            List<String> missingFields,
            List<ColumnView> columns,
            int rowsTotal,
            int rowsValid,
            int rowsWarning,
            int rowsError,
            UUID createdBy,
            Instant createdAt,
            Instant validatedAt,
            Instant committedAt,
            UUID committedBy,
            int rowsCreated,
            int rowsUpdated,
            boolean frozen,
            String note
    ) {
    }

    public record BatchDetail(BatchView batch, List<RowView> rows) {
    }

    public record MappingRequest(Map<String, String> mapping) {
    }

    public record ValidateRequest(String note) {
    }

    public record CommitRequest(String note) {
    }
}
