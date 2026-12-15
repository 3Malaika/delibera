package cm.sji.delibera.rules.domain;

import cm.sji.delibera.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "rule_condition")
public class RuleCondition extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_version_id", nullable = false)
    private RuleVersion ruleVersion;

    @Column(name = "group_code", nullable = false, length = 32)
    private String groupCode = "normal";

    @Column(name = "kind", nullable = false, length = 48)
    private String kind;

    @Column(name = "operator", nullable = false, length = 16)
    private String operator;

    @Column(name = "threshold_value", precision = 12, scale = 4)
    private BigDecimal value;

    @Column(name = "target_level")
    private Integer targetLevel;

    @Column(name = "ue_code")
    private String ueCode;

    @Column(name = "label")
    private String label;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public RuleVersion getRuleVersion() {
        return ruleVersion;
    }

    public void setRuleVersion(RuleVersion version) {
        this.ruleVersion = version;
    }

    public String getGroupCode() {
        return groupCode;
    }

    public void setGroupCode(String groupCode) {
        this.groupCode = groupCode;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public Integer getTargetLevel() {
        return targetLevel;
    }

    public void setTargetLevel(Integer targetLevel) {
        this.targetLevel = targetLevel;
    }

    public String getUeCode() {
        return ueCode;
    }

    public void setUeCode(String ueCode) {
        this.ueCode = ueCode;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
