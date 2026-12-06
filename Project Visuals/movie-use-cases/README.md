# Movie use-case diagrams

Each use case has a **class diagram** and a separate **sequence diagram**. All six
files are editable PlantUML (`.puml`) sources for the PlantUML Integration plugin
installed in IntelliJ. The previous native XML `.uml` files have been replaced.

| Use case | Class diagram: boxes, members and relationships | Sequence diagram: ordered runtime calls |
| --- | --- | --- |
| 6. View Movie Details | [06-view-movie-details-class.puml](06-view-movie-details-class.puml) | [06-view-movie-details-sequence.puml](06-view-movie-details-sequence.puml) |
| 7. Add Movie to Saved Movies | [07-add-saved-movie-class.puml](07-add-saved-movie-class.puml) | [07-add-saved-movie-sequence.puml](07-add-saved-movie-sequence.puml) |
| 8. Remove Saved Movie from Profile | [08-remove-saved-movie-class.puml](08-remove-saved-movie-class.puml) | [08-remove-saved-movie-sequence.puml](08-remove-saved-movie-sequence.puml) |

## Open in IntelliJ IDEA

Open a **`-class.puml`** file and display the PlantUML preview to see the class
boxes, attributes and operations. Open its **`-sequence.puml`** companion to see
lifelines and messages. PlantUML supports both diagram types; their declarations
determine what is drawn.

The class sources specify `!pragma layout smetana`, PlantUML's Java layout engine.
They render locally without installing Graphviz or registering XML schemas. This
matters on this laptop because the standalone default renderer reports that the
`dot` executable is missing. These files use the PlantUML plugin rather than
IntelliJ's native Java diagram XML viewer.

## Reading the class diagrams

Classes and interfaces contain the fields and operations relevant to that use
case, with names, parameter/return types and declared visibility checked against
the Java source. Unrelated Swing layout helpers and other features are omitted
to keep the diagrams readable. No protected members are invented where the Java
classes declare none.

| Notation | Meaning |
| --- | --- |
| `+` | Public; interface operations are public implicitly in Java |
| `-` | Private |
| `#` | Protected |
| `~` | Package visibility |
| `Child --\|> Parent` | Extends: solid line, hollow triangle |
| `Implementation ..\|> Interface` | Implements: dashed line, hollow triangle |
| `Owner --> Dependency` | Association through a stored reference |
| `Caller ..> Dependency` | Uses/calls/creates: dashed dependency arrow |

Class headers use simple names to keep the boxes compact. Classes are grouped by
role within their architecture layer, with the same color repeated across that
layer's groups. Folder tabs and reserved heading space keep layer labels away
from incoming arrows.

All previously shown class/interface members, visibility markers, inheritance,
interface implementations and stored-reference associations are retained.
Detailed method calls and payload descriptions are in the bottom guide and the
companion sequence diagram, rather than on crossing arrows. Reverse observer
notifications and parameter-only dependencies already expressed by signatures
are omitted as duplicate routes. The profile card's indirect `Consumer<String>`
callback is documented in the guide instead of being drawn as a direct
dependency on the controller.

The displayed names map to these Java packages:

| Diagram role | Source packages |
| --- | --- |
| Swing panels/cards | `view` (`JPanel` is `javax.swing.JPanel`) |
| Metadata request/presentation | `interface_adapter.movie_details` |
| Saved-movie request/presentation | `interface_adapter.saved_movies`, `interface_adapter.profile_overview` |
| JSON facade/session interface | `interface_adapter.movie_api` |
| Movie retrieval/mapping | `data_access.movie` |
| Saved-movie persistence | `data_access.account` |
| HTTP transport | `data_access.supabase` |
| Input/output/data ports, interactors and response DTOs | `use_case.movie_details`, `use_case.saved_movies` |
| Profile card data | `use_case.search_movie.MovieResult` |
| Movie/report entities | `entity.movie` |

Both diagram types identify the Clean Architecture layers with these colors:

| Layer | Background |
| --- | --- |
| Frameworks & Drivers | Blue `#E8F4FA` |
| Interface Adapters | Green `#E8F5E9` |
| Application Business Rules | Orange `#FFF0DA` |
| Enterprise Business Rules | Yellow `#FFF8D5` |

UC6 labels the two reusable outputs: `MovieJsonOutput.details(String)` returns a
fresh native-field `JSONObject`, and `MovieMetadataPanel` is the embeddable Swing
`JPanel`. The JSON facade invokes the same details use case as an alternative
consumer. The Supabase Edge function uses the DTDD secret server-side and returns
movie data.

UC7 and UC8 use the shared saved-movie input, output and persistence interfaces.
The sequences show captured account/session guards, save POST or removal DELETE,
verification GET, confirmed UI updates and failures. Mutation and verification
are separate requests; a failed readback does not roll back a successful write.

## Verification

All six PlantUML sources are syntax-checked and locally rendered with the
installed PlantUML engine. Class-diagram renders are visually reviewed, with
member/relationship preservation checks and layer-heading/arrow overlap checks.
Temporary rendered previews are kept outside the repository; this folder stores
source files only. Diagram layout edits do not change application behavior.
