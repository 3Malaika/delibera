package cm.sji.delibera.rules.domain;

import cm.sji.delibera.academic.domain.Establishment;
import cm.sji.delibera.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * Scope of a passage rule. The scope is data: adding a third establishment or
 * a new programme never requires a code change. No threshold is stored here;
 * values live in {@link RuleCondition} and only as demonstration data until the
 * academic authority approves them (issue #4).
 */
@Entity
@Table(name = "rule_definition")
public class RuleDefinition extends BaseEntity {

    @Column(name = "rule_key", nullable = false, unique = true)
    private String key;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "establishment_id", nullable = false)
    private Establishment establishment;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "cycle_code")
    private String cycleCode;

    @Column(name = "programme_code")
    private String programmeCode;

    @Column(name = "speciality_code")
    private String specialityCode;

    @Column(name = "from_level", nullable = false)
    private int fromLevel;

    @Column(name = "to_level", nullable = false)
    private int toLevel;

    @Column(name = "academic_year_label", nullable = false)
    private String academicYearLabel;

    @Column(name = "created_by")
    private UUID createdBy;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public Establishment getEstablishment() {
        return establishment;
    }

    public void setEstablishment(Establishment establishment) {
        this.establishment = establishment;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getCycleCode() {
        return cycleCode;
    }

    public void setCycleCode(String cycleCode) {
        this.cycleCode = cycleCode;
    }

    public String getProgrammeCode() {
        return programmeCode;
    }

    public void setProgrammeCode(String programmeCode) {
        this.programmeCode = programmeCode;
    }

    public String getSpecialityCode() {
        return specialityCode;
    }

    public void setSpecialityCode(String specialityCode) {
        this.specialityCode = specialityCode;
    }

    public int getFromLevel() {
        return fromLevel;
    }

    public void setFromLevel(int fromLevel) {
        this.fromLevel = fromLevel;
    }

    public int getToLevel() {
        return toLevel;
    }

    public void setToLevel(int toLevel) {
        this.toLevel = toLevel;
    }

    public String getAcademicYearLabel() {
        return academicYearLabel;
    }

    public void setAcademicYearLabel(String academicYearLabel) {
        this.academicYearLabel = academicYearLabel;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(UUID createdBy) {
        this.createdBy = createdBy;
    }
}
