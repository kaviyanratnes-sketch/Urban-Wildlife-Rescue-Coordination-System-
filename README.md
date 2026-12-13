# Urban Wildlife Rescue Coordination System

A Java console application for the Object-Oriented Design coursework. Members of the public report injured,
trapped or displaced wildlife. The program works out how urgent each report is, finds rescue teams that are able to
help, and follows each incident until the rescue is completed. All data is stored in CSV files.

## Requirements
- Java 17 or newer
- Maven (IntelliJ IDEA has it built in)

## How to run
**In IntelliJ IDEA**
1. File > Open, choose this folder (or its `pom.xml`) and open it as a project. Wait for Maven to finish importing.
2. Open `src/main/java/wildliferescue/RescueApp.java` and run it.

**From the command line**

    mvn package
    java -jar target/urban-wildlife-rescue-1.0.jar

When the program starts it prints the data folder it is using and how many rows it loaded, for example:

    Data folder: C:\...\UrbanWildlifeRescue\data
    Loaded 6 row(s) from teams.csv
    Loaded 8 row(s) from incidents.csv

### Where the program looks for the data
It looks for a folder called `data` that holds `teams.csv` or `incidents.csv`: first in the folder the program was
started from, then in up to three parent folders. You can also give a folder as an argument. If nothing is found, it
asks you to type the folder path. Changes are saved to these files automatically after every change.

## Who are you? (roles)
When the program starts it asks who is using it. Each role sees only its own menu. Option 0 logs out and goes back to
this question.

| Role | How to log in | Menu options |
|---|---|---|
| Reporter | nothing needed | 1 Report an incident, 10 Load a CSV file |
| Rescue Coordinator | 4-digit PIN (default `1234`, 3 tries) | 1-7, 9, 10, 11 (everything except 8) |
| Rescue Team | the team ID, for example `T003` | 1 Report an incident, 2 View an incident (only incidents assigned to that team), 8 Update incident status (only that team's incidents) |

The PIN is a simple guard, not real security. It is typed in plain text and kept in `AccessControl.DEFAULT_PIN`.

## Menu
| Option | What it does |
|---|---|
| 1 | Report an incident (every answer is checked and asked again if wrong) |
| 2 | View one incident |
| 3 / 4 | List pending incidents / all incidents, most urgent first |
| 5 / 6 | Register a rescue team / list teams |
| 7 | Find suitable teams for an incident that is waiting for a team, and assign one |
| 8 | Rescue team only: move one of its incidents to the next status |
| 9 | Save a summary report (`data/report.txt`) |
| 10 | Load another CSV file (bad rows are skipped and listed) |
| 11 | Concurrent demo: several reports processed on worker threads |
| 0 | Log out |

## Rules
**Priority score (0-100)** = condition points + 30 if the animal is in immediate danger + 5 per animal (maximum 20)
+ risk points of the place.

| Condition | Points | Environment | Points |
|---|---|---|---|
| Injured | 30 | Road | 20 |
| Trapped | 25 | Rooftop | 16 |
| Abandoned | 15 | Water | 14 |
| Displaced | 10 | Residential | 8 |
| | | Park | 5 |

Levels: Critical 75 and above, High 55-74, Medium 30-54, Low below 30.

**A team is suitable** when it handles the animal type, has the needed skills (`BIRD_HANDLING`, `REPTILE_HANDLING` or
`MAMMAL_HANDLING`, plus `HEIGHT_RESCUE` for rooftops and `WATER_RESCUE` for water), has all the equipment asked for,
is not marked unavailable, and has not reached its maximum number of incidents. Teams in the same area as the incident
are listed first, then the teams with the least work.

**Status order:** PENDING_ASSIGNMENT, ASSIGNED, IN_PROGRESS, COMPLETED. A completed incident frees the team.

## CSV files
Lists inside a cell are separated by `|`. A cell with a comma is written in "double quotes". Cells cannot contain line
breaks.

`teams.csv`

    teamId,baseArea,members,categories,skills,equipment,status,maxIncidents
    T001,Colombo,Nimal Perera:Team Leader|Kasun Silva:Climber,BIRD,BIRD_HANDLING|HEIGHT_RESCUE,Net|Animal carrier,AVAILABLE,2

`incidents.csv` (18 columns). The priority score and level may be left empty because the program calculates them.

    incidentId,animalType,species,condition,address,area,environment,animalCount,immediateDanger,specialRequirements,reporterName,reporterPhone,reporterEmail,reportedAt,priorityScore,priorityLevel,status,assignedTeamId

If a row is wrong (bad animal type, missing address, wrong number of columns and so on) the program skips that row,
shows the line number and the reason, and keeps loading the rest. If the file is missing or the first line is not the
expected header, the file is not loaded and a message explains why.

## Project structure
    pom.xml
    data/                        teams.csv, incidents.csv
    src/main/java/wildliferescue
        RescueApp.java           start of the program, finds the data folder and loads the files
        model/                   Person, Reporter, TeamMember, Animal, Bird, Reptile, Mammal,
                                 RescueIncident, RescueTeam, Role, Condition, Environment, IncidentStatus, PriorityLevel
        service/                 IncidentManager, PriorityCalculator, ReportTask, AccessControl
        io/                      FileManager (reads and writes the CSV files)
        ui/                      ConsoleUI (the menu and input checking)
        exception/               RescueException and its 4 child exceptions
        util/                    AppLogger (writes logs/rescue.log)
    src/test/java/wildliferescue JUnit tests

## Object-oriented concepts and where to find them
| Concept | Where |
|---|---|
| Classes, objects, constructors | `RescueIncident`, `RescueTeam`, `Reporter`, ... (constructors check the data and throw `InvalidInputException`) |
| Encapsulation, access specifiers | private fields with getters and setters, public methods, private helper methods |
| Inheritance | `Person` > `Reporter`, `TeamMember`. `Animal` > `Bird`, `Reptile`, `Mammal`. `RescueException` > 4 exceptions |
| Polymorphism | `getRole()`, `getCategory()`, `getAdvice()` give a different answer in each subclass |
| Abstraction | abstract classes `Person` and `Animal` with abstract methods |
| Methods and return types | `int`, `String`, `boolean`, `List`, `void` and objects (`Animal.createAnimal` returns an `Animal`) |
| File handling | `FileManager`: reading, writing, skipping bad rows, saving through a temporary file |
| Exception handling | custom checked exceptions, caught in `ConsoleUI` and `IncidentManager` |
| Input validation | menu answers, phone and email, animal count, CSV rows, 4-digit PIN, team ID |
| Enums | `Role` (which menu options each user may use), `Condition`, `Environment`, `IncidentStatus`, `PriorityLevel` |
| Concurrency | `ExecutorService` with 4 worker threads, `ReportTask` (`Callable`), `synchronized` methods in `IncidentManager` |

## Tests
Run `mvn test`, or right-click `src/test/java` in IntelliJ and choose Run All Tests. There are 52 tests for priority
scoring, the model classes, the manager rules, CSV file handling, concurrency, and the roles and PIN. Run the tests from the project
folder so the sample files in `data/` are found.

## Log file
Messages (new incidents, assignments, skipped rows, save errors) are written to `logs/rescue.log`.
