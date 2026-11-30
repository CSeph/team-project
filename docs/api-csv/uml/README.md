# UML diagrams

| File | Purpose |
| --- | --- |
| `1a-Movie-Class-Design` | Movie search/details provider ports, entities, JSON output, and metadata output classes. |
| `1b-CSV-Class-Design` | Account/persistence ports, entities, profile restoration, preferences, and CSV files. |
| `2a-Panel-Cross-Layer-Calls` | Runtime calls and payloads from movie selection to OUTPUT 2. |
| `2b-JSON-Cross-Layer-Calls` | Runtime calls and payloads to OUTPUT 1 for search and details. |
| `3-Whole-Project-Architecture` | Current project subsystems; `[T]`/gold nodes mark this contribution. |

Each diagram has editable PlantUML source (`.puml`) and a rendered vector image (`.svg`). `Movie-API-Architecture.pdf` contains all five as vector pages at readable large-format sizes. Open or zoom the PDF/SVG for the full class relationships.

Layer background colors: pale yellow = enterprise business rules; pale pink = application business rules and ports; pale green = interface adapters; pale blue = frameworks/drivers and composition. The whole-project view additionally uses gold **node** fills and `[T]` labels to highlight this contribution; package backgrounds still identify architectural layers.

Class diagrams use dashed hollow-triangle arrows for interface implementation, dashed arrows for source dependencies, solid arrows for associations/use, filled diamonds for composition, and open diamonds for aggregation. Multiplicities appear where the relationship is a collection or owned part. Sequence diagrams show runtime method dispatch and returned payloads, which can travel outward without reversing the compile-time dependency rule.

To regenerate SVGs with PlantUML 1.2024.7:

```sh
java -Djava.awt.headless=true -jar /path/to/plantuml.jar -tsvg docs/api-csv/uml/*.puml
```

The class diagrams use Graphviz layout; the whole-project package view uses the Smetana layout engine. A Graphviz WebAssembly runner was used to render the committed class diagrams without installing a native system dependency. Regenerate the combined PDF from the final SVGs using an SVG-to-PDF tool while retaining vector text; the committed PDF is already rendered.
