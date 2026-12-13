package tn.hide.orientation.catalog;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

/** Data entered by the admin to create or edit an opportunity (UC10). */
public class OpportunityForm {
    private String type = "TRAINING";
    private String title;
    private String description;
    private Level level;
    private String location;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate deadline;
    private String link;
    private String providerName;
    private String providerType;
    private String providerCity;
    private List<RuleForm> rules = new ArrayList<>();

    public OpportunityForm() {
        for (int i = 0; i < CatalogService.RULE_SLOTS; i++) rules.add(new RuleForm());
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Level getLevel() { return level; }
    public void setLevel(Level level) { this.level = level; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }
    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public String getProviderType() { return providerType; }
    public void setProviderType(String providerType) { this.providerType = providerType; }
    public String getProviderCity() { return providerCity; }
    public void setProviderCity(String providerCity) { this.providerCity = providerCity; }
    public List<RuleForm> getRules() { return rules; }
    public void setRules(List<RuleForm> rules) { this.rules = rules; }
}
