package tn.hide.orientation.catalog;

/** Search filters of the catalog page (UC6). Any field may be null or blank = no filter. */
public record OpportunityFilter(String keyword, String type, Level level, String field) {
    public static OpportunityFilter none() { return new OpportunityFilter(null, null, null, null); }
}
