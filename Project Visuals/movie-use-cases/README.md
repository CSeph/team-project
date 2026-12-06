# Movie use-case diagrams — CSC207 notation

These sources use the PlantUML structures demonstrated in the CSC207 course-notes
project's `plantuml` folder, including its exercises. Project class names, types,
method calls and color values are supplied by this application.

| Use case | Class diagram | Numbered Clean Architecture flow |
| --- | --- | --- |
| 6. View Movie Details | [06-view-movie-details-class.puml](06-view-movie-details-class.puml) | [06-view-movie-details-flow.puml](06-view-movie-details-flow.puml) |
| 7. Add Movie to Saved Movies | [07-add-saved-movie-class.puml](07-add-saved-movie-class.puml) | [07-add-saved-movie-flow.puml](07-add-saved-movie-flow.puml) |
| 8. Remove Saved Movie from Profile | [08-remove-saved-movie-class.puml](08-remove-saved-movie-class.puml) | [08-remove-saved-movie-flow.puml](08-remove-saved-movie-flow.puml) |

The course folder contains class diagrams and numbered scenario diagrams such as
`ca-flow.puml`. It does not demonstrate lifeline/sequence syntax. The former
sequence files are therefore replaced with explicitly named **flow** diagrams.
The numbered arrows describe the main call order; attached method notes explain
failures, account guards and readback verification.

## Course examples used

Paths below are relative to the course-notes project's `plantuml` folder.

| Structure | Example |
| --- | --- |
| Class/interface boxes, attributes, methods, constructors, visibility and return types | `uml-vehicles.puml:6–25`, `uml-accounts.puml:6–25` |
| Static members | `builder.puml:21`, `observer.puml:19` |
| Inheritance and interface implementation arrows | `uml-vehicles.puml:28–30`, `dip.puml:20` |
| Solid uses/delegation arrows and captions | `abstract-factory.puml:20–21`, `adapter-delegation.puml:16` |
| Colored architecture packages and style blocks | `ca.puml:13–28`, `ca.puml:30–69` |
| Package aliases, together-groups, hidden/directional layout links | `ca.puml:30–45`, `ca.puml:87–117` |
| Numbered scenario arrows | `ca-flow.puml:105–144` |
| Notes attached to a method | `builder.puml:28–34`, `facade.puml:24–30` |
| Text visibility symbols | `exercises/vehicles-uml-starter.puml:13–19` |

The diagrams use `+` for public, `-` for private and `#` where a member is
protected. No protected members are invented. Static operations follow the
course's member-marker order. Parent/interface triangles and solid uses arrows
follow the examples above.

## Architecture and outputs

The class diagrams retain their selected members and visibility. Unrelated UI
layout helpers and other features remain omitted. Package prefixes appear in
source comments or the package mapping below, keeping class headers short.

| Layer | Color | Relevant Java packages |
| --- | --- | --- |
| Frameworks & Drivers | Blue `#E8F4FA` | `view`, `data_access.supabase` HTTP transport |
| Interface Adapters | Green `#E8F5E9` | `interface_adapter.movie_details`, `interface_adapter.saved_movies`, `interface_adapter.profile_overview`, `interface_adapter.movie_api`, movie/account data adapters |
| Application Business Rules | Orange `#FFF0DA` | `use_case.movie_details`, `use_case.saved_movies`, `use_case.search_movie.MovieResult` |
| Enterprise Business Rules | Yellow `#FFF8D5` | `entity.movie` |

UC6 has two reusable outputs: `MovieJsonOutput.details(String)` returns a fresh
native-field `JSONObject`, and `MovieMetadataPanel` is an embeddable Swing
`JPanel`. The JSON facade uses the same application ports as the panel. HTTP JSON
is handled outside the business-rule layer; the Edge function keeps the DTDD key
server-side.

UC7 and UC8 pass `Movie`, `List<Movie>` and response DTOs through application
interfaces. The Supabase adapter converts persistence requests/responses to JSON.
Save uses the already-loaded metadata. Mutation and verification are separate
requests: a failed verification reports failure without claiming a rollback.

## Preview and verification

Open a `.puml` file with IntelliJ's PlantUML Integration preview. The course notes
explain that class diagrams use Graphviz (`03-relationships-between-classes.md`,
lines 1006–1012). Graphviz is installed locally; its executable is
`/opt/homebrew/bin/dot`. If IntelliJ cannot locate it automatically, select that
path in the plugin's Graphviz executable setting.

All six files are checked and rendered with the default local PlantUML/Graphviz
renderer, without non-course renderer directives in the UML sources. Source-scope checks
compare the constructs with the course examples, and member-preservation checks
compare the class diagrams with their previous versions. Preview images remain
outside this repository. These documentation changes do not alter Java behavior.
