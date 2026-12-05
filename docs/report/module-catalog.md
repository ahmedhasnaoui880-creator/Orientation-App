# Module: Catalog (M5 - Maram)

The catalog module stores the opportunities (programmes, trainings, scholarships) that the matching engine
recommends: an abstract `Opportunity` with three subclasses built by `OpportunityFactory`, each carrying
`EligibilityRule`s. `CatalogService` gives Matching the published list through `OpportunityProvider`, filters the
catalog by keyword, type, level and field (UC6), and lets the admin create, edit, publish and withdraw
opportunities (UC10). Each rule value is validated per criterion before saving, because a malformed value would
crash an evaluator at recommendation time. Ten real opportunities with official links are loaded from
`seed/opportunities.csv` by `OpportunitySeeder`. Tests: `CatalogServiceTest` and `OpportunityCsvTest`; diagrams:
class diagram (catalog part) and SD4.
