# Historical UML artifacts

The PlantUML sources, SVGs, and `Movie-API-Architecture.pdf` in this directory describe the **pre-merge** movie/CSV implementation. They are retained as historical files and are not an accurate diagram of the current `twang` integration with `main`.

| Artifact prefix | Historical subject | Current limitation |
| --- | --- | --- |
| `1a-Movie-Class-Design` | Movie provider ports, entities, JSON, and metadata views | Does not show the `MovieFeature` installation facade or extracted `MovieReportsPanel`. |
| `1b-CSV-Class-Design` | Old account/preference implementation | References replaced CSV machinery and schemas; current storage is `main`'s unchanged account/settings DAO plus `TriggerPreferencesAdapter`. |
| `2a-Panel-Cross-Layer-Calls` | Movie selection to metadata output | High-level boundary direction remains useful, but composition and report ownership have changed. |
| `2b-JSON-Cross-Layer-Calls` | JSON search/details calls | Illustrates the original shared-use-case output approach; verify class and method details against current source. |
| `3-Whole-Project-Architecture` | Earlier project overview | Predates merged account, logout, trigger-settings, and movie installation changes. |

The historical whole-project PlantUML label now names `MovieFeature` as the composition component; the existing SVG/PDF rendering has not been regenerated. The other relationships still require architectural revision.

The old background colors indicate entity rules, application rules/ports, interface adapters, and outer frameworks/composition. These conventions do not make the diagrams current. No new diagram or rendered image is generated as part of this merge.

For the current design, use [DESIGN.md](../DESIGN.md), [file contributions](../FILES.md), and source Javadocs. The public outputs remain `MovieJsonOutput` and `MovieMetadataPanel`; report interactions now belong to `MovieReportsPanel`, and account persistence follows `main`'s existing settings port. Regenerate diagrams only after updating their PlantUML sources to those contracts; rendering the old sources again will reproduce outdated information.
