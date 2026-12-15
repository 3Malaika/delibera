package cm.sji.delibera.rules.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class RuleDtos {

    private RuleDtos() {
    }

    public record ConditionView(
            UUID id,
            String groupCode,
            String kind,
            String operator,
            BigDecimal value,
            Integer targetLevel,
            String ueCode,
            String label,
            int sortOrder
    ) {
    }

    public record VersionView(
            UUID id,
            int versionNumber,
            String status,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            boolean simulation,
            String justification,
            UUID createdBy,
            UUID approvedBy,
            Instant approvedAt,
            Instant activatedAt,
            boolean frozen,
            List<ConditionView> conditions
    ) {
    }

    public record RuleView(
            UUID id,
            String key,
            String label,
            String establishmentCode,
            String cycleCode,
            String programmeCode,
            String specialityCode,
            int fromLevel,
            int toLevel,
            String academicYearLabel,
            List<VersionView> versions
    ) {
    }

    public record ConditionInput(
            String groupCode,
            @NotBlank String kind,
            @NotBlank String operator,
            BigDecimal value,
            Integer targetLevel,
            String ueCode,
            String label,
            @Min(0) int sortOrder
    ) {
    }

    public record CreateRuleRequest(
            @NotBlank String establishmentCode,
            @NotBlank String key,
            @NotBlank String label,
            String cycleCode,
            String programmeCode,
            String specialityCode,
            @Min(1) int fromLevel,
            @Min(1) int toLevel,
            @NotBlank String academicYearLabel,
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            boolean simulation,
            String justification,
            List<ConditionInput> conditions
    ) {
    }

    public record CreateVersionRequest(
            LocalDate effectiveFrom,
            LocalDate effectiveTo,
            boolean simulation,
            String justification,
            List<ConditionInput> conditions
    ) {
    }

    public record TransitionRequest(String motif) {
    }

    public record SimulationDecision(String decision, long count) {
    }

    public record SimulationResult(
            UUID ruleId,
            String ruleKey,
            int versionNumber,
            boolean simulation,
            long studentsInScope,
            long evaluatedWithData,
            List<SimulationDecision> decisions,
            List<String> notes
    ) {
    }

    public record TransitionResult(UUID ruleId, String status, int versionNumber) {
    }
}
