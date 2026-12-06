# Movie use-case diagrams

These diagrams describe the current implementation of Toby's three use cases in
the project README. They document existing code; they do not add application
behavior.

| Use case | IntelliJ native class diagram (XML source) | Sequence diagram (PlantUML source) |
| --- | --- | --- |
| 6. View Movie Details | [06-view-movie-details.uml](06-view-movie-details.uml) | [06-view-movie-details-sequence.puml](06-view-movie-details-sequence.puml) |
| 7. Add Movie to Saved Movies | [07-add-saved-movie.uml](07-add-saved-movie.uml) | [07-add-saved-movie-sequence.puml](07-add-saved-movie-sequence.puml) |
| 8. Remove Saved Movie from Profile | [08-remove-saved-movie.uml](08-remove-saved-movie.uml) | [08-remove-saved-movie-sequence.puml](08-remove-saved-movie-sequence.puml) |

## Open in IntelliJ IDEA

Open the project and let Java indexing finish, then open a `.uml` file from the
Project tool window. It uses IntelliJ's bundled **Diagrams** plugin and Java
diagram provider (`<ID>JAVA</ID>`), not PlantUML. The XML lists existing Java
class/interface names, positions, attached notes, and display settings. IntelliJ
derives members and relationships from the project's Java source; the empty
`<edges />` element supplies no custom edge routes and does not hide relationships.
Public members are selected initially to keep the diagrams readable. Use the
diagram's member controls to show more, and **Fit Content** to see all nodes.
See [IntelliJ's class diagram documentation](https://www.jetbrains.com/help/idea/class-diagram.html).

The bundled Java diagram provider does not supply sequence diagrams. Open each
`.puml` file with the **PlantUML Integration** plugin already installed on this
laptop to see its preview. These three files are explicitly a plugin fallback,
not native IntelliJ diagram XML. All six artifacts remain editable source files;
no generated pictures are included.

## Layers and relationships

Each native class has an attached note identifying its Clean Architecture layer
and the methods/data involved. The inspected native Java `.uml` format does not
persist custom layer backgrounds or custom relationship captions. Its arrows
show source dependencies and interface realizations, rather than runtime order.
Anonymous request-output adapters and method-reference callbacks are explained
in notes; they are not invented as named Java classes. Ordered method calls,
payloads, asynchronous execution and failure paths appear in the sequence files.

The sequence diagrams use these layer colors:

| Layer | Color | Responsibilities shown |
| --- | --- | --- |
| Frameworks & Drivers | Blue `#E8F4FA` | Swing views, composition, HTTP transport, hosted services/database |
| Interface Adapters | Green `#E8F5E9` | Controllers, presenters, view models, JSON mapping, Supabase data adapters, session port |
| Application Business Rules | Orange `#FFF0DA` | Interactors, input/output/data-access interfaces and response DTOs |
| Enterprise Business Rules | Yellow `#FFF8D5` payload notes | Immutable `entity.movie.Movie` values exchanged between layers |

UC6 identifies both reusable outputs: **OUTPUT 1** is
`MovieApiFactory.jsonOutput()` -> `MovieJsonOutput.details(String)` -> a fresh
`JSONObject` with native provider fields; **OUTPUT 2** is the existing
`MovieMetadataPanel` (`JPanel`). The JSON facade is an alternative consumer of the
same details use case, not a required step inside the Swing flow. The Edge
function reads `dtdd` server-side; it returns movie JSON, never the API key.

UC7 and UC8 share `SavedMoviesInputBoundary`, `SavedMoviesInteractor`,
`SavedMoviesDataAccessInterface` and `SavedMoviesOutputBoundary`. Their sequence
diagrams distinguish the save POST from the owner-filtered removal DELETE,
followed by a GET confirming membership before updating the views. Account and
request guards prevent results being displayed under a different active account.
Mutation and readback are separate requests: a readback failure reports an error
and retains the last confirmed UI collection; it does not roll back a successful
write. Both existing profile callbacks and the details-page button are shown.

## Verification

- Each native XML document is parsed and its class/interface names and note
  targets checked against the current Java source. Its format/settings were
  checked against the installed IntelliJ Java diagram serializer. Visual opening
  in the IDE has not been verified in this task.
- All three sequence sources pass the installed PlantUML syntax check.
- `mvn validate` reports **0 Checkstyle violations**. No Java, test, build or
  Checkstyle configuration files were changed for these diagrams.
