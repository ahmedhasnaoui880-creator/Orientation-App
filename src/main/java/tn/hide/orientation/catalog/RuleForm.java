package tn.hide.orientation.catalog;

/** One eligibility rule line of the admin form. A line with no criterion and no value is ignored. */
public class RuleForm {
    private Criterion criterion;
    private String value;
    private boolean mandatory = true;

    public RuleForm() {}
    public RuleForm(Criterion criterion, String value, boolean mandatory) {
        this.criterion = criterion; this.value = value; this.mandatory = mandatory;
    }

    public Criterion getCriterion() { return criterion; }
    public void setCriterion(Criterion criterion) { this.criterion = criterion; }
    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }
    public boolean isMandatory() { return mandatory; }
    public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }
}
