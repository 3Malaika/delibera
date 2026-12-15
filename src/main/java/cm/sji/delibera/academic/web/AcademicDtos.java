package cm.sji.delibera.academic.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AcademicDtos {

    private AcademicDtos() {
    }

    public record EstablishmentView(UUID id, String code, String name, String accentColor, boolean active) {
    }

    public record AcademicYearView(UUID id, String label, LocalDate startsOn, LocalDate endsOn, String status) {
    }

    public record SemesterView(UUID id, String code, String label, int orderIndex) {
    }

    public record EvaluationTypeView(UUID id, String code, String label, BigDecimal defaultWeight, boolean active) {
    }

    public record SpecialityView(UUID id, String code, String label, String programmeCode, boolean active) {
    }

    public record ClassGroupView(UUID id, String code, String label, String levelCode, String academicYearLabel,
                                 boolean active) {
    }

    public record LevelNode(UUID id, String code, String label, int orderIndex, boolean active,
                            List<ClassGroupView> classes) {
    }

    public record ProgrammeNode(UUID id, String code, String label, boolean active,
                                List<SpecialityView> specialities, List<LevelNode> levels) {
    }

    public record CycleNode(UUID id, String code, String label, boolean active, List<ProgrammeNode> programmes) {
    }

    public record ReferentialTree(
            EstablishmentView establishment,
            List<AcademicYearView> academicYears,
            List<CycleNode> cycles,
            List<SemesterView> semesters,
            List<EvaluationTypeView> evaluationTypes
    ) {
    }

    public record UeView(UUID id, String code, String label, int level, String semesterCode, BigDecimal credits,
                         String programmeCode, String establishmentCode, boolean active, Long version) {
    }

    public record EcView(UUID id, String code, String label, BigDecimal credits, String ueCode, boolean active) {
    }

    public record EvaluationView(UUID id, String code, String label, BigDecimal maxScore, BigDecimal weight,
                                 String typeCode, String ueCode, boolean active) {
    }

    public record StudentView(UUID id, String matricule, String firstName, String lastName, int level,
                              String programmeCode, String establishmentCode, boolean active) {
    }

    public record MetaProgramme(UUID id, String code, String label) {
    }

    public record MetaCycle(UUID id, String code, String label, List<MetaProgramme> filieres) {
    }

    public record MetaEstablishment(UUID id, String code, String name, String accentColor, List<MetaCycle> cycles) {
    }

    public record MetaView(
            List<MetaEstablishment> establishments,
            List<AcademicYearView> academicYears,
            List<EvaluationTypeView> evaluationTypes,
            boolean demoMode
    ) {
    }

    public record ResultCount(long results) {
    }

    public record SessionView(
            UUID id,
            String code,
            String status,
            Instant createdAt,
            AcademicYearView academicYear,
            EstablishmentView establishment,
            @JsonProperty("_count") ResultCount count
    ) {
    }

    public record EstablishmentRequest(@NotBlank String code, @NotBlank String name, String accentColor,
                                       Boolean active) {
    }

    public record AcademicYearRequest(@NotBlank String label, @NotNull LocalDate startsOn, @NotNull LocalDate endsOn,
                                      String status) {
    }

    public record CycleRequest(@NotBlank String establishmentCode, @NotBlank String code, @NotBlank String label,
                               Boolean active) {
    }

    public record ProgrammeRequest(@NotBlank String establishmentCode, @NotBlank String cycleCode,
                                   @NotBlank String code, @NotBlank String label, Boolean active) {
    }

    public record SpecialityRequest(@NotBlank String establishmentCode, @NotBlank String programmeCode,
                                    @NotBlank String code, @NotBlank String label, Boolean active) {
    }

    public record LevelRequest(@NotBlank String establishmentCode, @NotBlank String programmeCode,
                               @NotBlank String code, @NotBlank String label, @Min(0) int orderIndex,
                               Boolean active) {
    }

    public record ClassGroupRequest(@NotBlank String establishmentCode, @NotBlank String programmeCode,
                                    @NotBlank String levelCode, @NotBlank String academicYearLabel,
                                    @NotBlank String code, @NotBlank String label, Boolean active) {
    }

    public record SemesterRequest(@NotBlank String code, @NotBlank String label, @Min(0) int orderIndex) {
    }

    public record UeRequest(
            @NotBlank String establishmentCode,
            String programmeCode,
            @NotBlank String code,
            @NotBlank String label,
            @Min(1) int level,
            @NotBlank String semesterCode,
            @NotNull @DecimalMin("0.01") BigDecimal credits,
            Boolean active
    ) {
    }

    public record EcRequest(
            @NotBlank String establishmentCode,
            @NotBlank String ueCode,
            @NotBlank String code,
            @NotBlank String label,
            @NotNull @DecimalMin("0.01") BigDecimal credits,
            Boolean active
    ) {
    }

    public record EvaluationRequest(
            @NotBlank String establishmentCode,
            @NotBlank String ueCode,
            @NotBlank String typeCode,
            @NotBlank String code,
            @NotBlank String label,
            @NotNull @DecimalMin("0.01") BigDecimal maxScore,
            @NotNull @DecimalMin("0.01") BigDecimal weight,
            Boolean active
    ) {
    }

    public record StudentRequest(
            @NotBlank String establishmentCode,
            String programmeCode,
            @NotBlank String matricule,
            @NotBlank String firstName,
            @NotBlank String lastName,
            @Min(1) int level,
            Boolean active
    ) {
    }

    public record ActiveRequest(boolean active, String motif) {
    }
}
