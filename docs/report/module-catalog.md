# Module: Catalog (M5 - Maram)

The catalog module stores the opportunities (programmes, trainings, scholarships) that the matching engine
recommends. An opportunity is an abstract `Opportunity` with three subclasses, built by `OpportunityFactory`
from the admin form; its eligibility is a list of `EligibilityRule(criterion, operator, value, mandatory)`.
`CatalogService` provides the published list to Matching through the `OpportunityProvider` interface, filters the
catalog by keyword, type, level and field (UC6), and lets the admin create, edit, publish and withdraw
opportunities (UC10). Because a malformed rule value would crash a rule evaluator when recommendations are
computed, every rule is validated per criterion (decimal range, age, `LANGUAGE:LEVEL`, ...) before it is saved.
Ten real opportunities, each with its official link, are loaded from `seed/opportunities.csv` by
`OpportunitySeeder`. Tests: `CatalogServiceTest` (validation, filters, admin flows) and `OpportunityCsvTest`
(the seed file respects the same validation). Sequence diagram: SD4 (`publish-opportunity.puml`).
