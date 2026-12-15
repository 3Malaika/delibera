package cm.sji.delibera.academic.domain;

import cm.sji.delibera.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Historical decision snapshot. It keeps the exact rule key/version used, so
 * changing a rule later never rewrites a past decision (D-02, A-15).
 */
@Entity
@Table(name = "deliberation_result", uniqueConstraints = @UniqueConstraint(name = "uk_result_session_student",
        columnNames = {"session_id", "student_id"}))
public class DeliberationResult extends BaseEntity {

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private DeliberationSession session;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "annual_credits", precision = 10, scale = 2)
    private BigDecimal annualCredits;

    @Column(name = "cumulative_credits", precision = 10, scale = 2)
    private BigDecimal cumulativeCredits;

    @Column(name = "average", precision = 8, scale = 3)
    private BigDecimal average;

    @Column(name = "debts_json", columnDefinition = "text")
    private String debtsJson;

    @Column(name = "applied_rule_key")
    private String appliedRuleKey;

    @Column(name = "applied_rule_version")
    private Integer appliedRuleVersion;

    @Column(name = "applied_rule_id")
    private UUID appliedRuleId;

    @Column(name = "proposed_decision", length = 64)
    private String proposedDecision;

    @Column(name = "decision", length = 64)
    private String decision;

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "motif", columnDefinition = "text")
    private String motif;

    @Column(name = "explanation_json", columnDefinition = "text")
    private String explanationJson;

    @Column(name = "computed_at", nullable = false)
    private Instant computedAt = Instant.now();

    public DeliberationSession getSession() {
        return session;
    }

    public void setSession(DeliberationSession session) {
        this.session = session;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public BigDecimal getAnnualCredits() {
        return annualCredits;
    }

    public void setAnnualCredits(BigDecimal annualCredits) {
        this.annualCredits = annualCredits;
    }

    public BigDecimal getCumulativeCredits() {
        return cumulativeCredits;
    }

    public void setCumulativeCredits(BigDecimal cumulativeCredits) {
        this.cumulativeCredits = cumulativeCredits;
    }

    public BigDecimal getAverage() {
        return average;
    }

    public void setAverage(BigDecimal average) {
        this.average = average;
    }

    public String getDebtsJson() {
        return debtsJson;
    }

    public void setDebtsJson(String debtsJson) {
        this.debtsJson = debtsJson;
    }

    public String getAppliedRuleKey() {
        return appliedRuleKey;
    }

    public void setAppliedRuleKey(String appliedRuleKey) {
        this.appliedRuleKey = appliedRuleKey;
    }

    public Integer getAppliedRuleVersion() {
        return appliedRuleVersion;
    }

    public void setAppliedRuleVersion(Integer appliedRuleVersion) {
        this.appliedRuleVersion = appliedRuleVersion;
    }

    public UUID getAppliedRuleId() {
        return appliedRuleId;
    }

    public void setAppliedRuleId(UUID appliedRuleId) {
        this.appliedRuleId = appliedRuleId;
    }

    public String getProposedDecision() {
        return proposedDecision;
    }

    public void setProposedDecision(String proposedDecision) {
        this.proposedDecision = proposedDecision;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public UUID getDecidedBy() {
        return decidedBy;
    }

    public void setDecidedBy(UUID decidedBy) {
        this.decidedBy = decidedBy;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Instant decidedAt) {
        this.decidedAt = decidedAt;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public String getExplanationJson() {
        return explanationJson;
    }

    public void setExplanationJson(String explanationJson) {
        this.explanationJson = explanationJson;
    }

    public Instant getComputedAt() {
        return computedAt;
    }

    public void setComputedAt(Instant computedAt) {
        this.computedAt = computedAt;
    }
}
