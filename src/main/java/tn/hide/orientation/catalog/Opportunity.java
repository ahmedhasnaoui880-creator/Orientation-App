package tn.hide.orientation.catalog;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Opportunity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String title;
    @Column(length = 2000) private String description;
    @Enumerated(EnumType.STRING) private Level level;
    private String location;
    private LocalDate deadline;
    @Enumerated(EnumType.STRING) private OpportunityStatus status = OpportunityStatus.DRAFT;
    private String link;
    @ManyToOne private Provider provider;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true) @JoinColumn(name = "opportunity_id")
    private List<EligibilityRule> rules = new ArrayList<>();
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true) @JoinColumn(name = "opportunity_id")
    private List<RequiredDocument> requiredDocuments = new ArrayList<>();

    protected Opportunity() {}
    protected Opportunity(String title, String description, Level level, String location,
                          LocalDate deadline, String link, Provider provider) {
        this.title = title; this.description = description; this.level = level;
        this.location = location; this.deadline = deadline; this.link = link; this.provider = provider;
    }

    public boolean isOpen() {
        return status == OpportunityStatus.PUBLISHED && (deadline == null || !deadline.isBefore(LocalDate.now()));
    }
    public void publish()  { status = OpportunityStatus.PUBLISHED; }
    public void withdraw() { status = OpportunityStatus.WITHDRAWN; }
    public void expire()   { status = OpportunityStatus.EXPIRED; }
    public void addRule(EligibilityRule r) { rules.add(r); }
    public void replaceRules(List<EligibilityRule> newRules) { rules.clear(); rules.addAll(newRules); }
    /** Admin edit (UC10). The type (Program/Training/Scholarship) and the status are not changed here. */
    public void update(String title, String description, Level level, String location,
                       LocalDate deadline, String link, Provider provider) {
        this.title = title; this.description = description; this.level = level;
        this.location = location; this.deadline = deadline; this.link = link; this.provider = provider;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Level getLevel() { return level; }
    public String getLocation() { return location; }
    public LocalDate getDeadline() { return deadline; }
    public OpportunityStatus getStatus() { return status; }
    public String getLink() { return link; }
    public Provider getProvider() { return provider; }
    public List<EligibilityRule> getRules() { return rules; }
    public List<RequiredDocument> getRequiredDocuments() { return requiredDocuments; }
    public abstract String getType();
}
