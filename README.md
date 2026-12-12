# Virtual Raised-Bed Crop Simulator

A desktop simulation of a backyard with raised beds, written in Java with a JavaFX interface.
The Gardener plants 17 crops, waters, fertilizes and treats them, watches the weather and the
days pass, and harvests the plants. Weather, soil, pests and plant health work together, so the
way the garden is looked after decides the yield.

Course project of CSE443 Object Oriented Analysis and Design, Gebze Technical University.
Team: Ayşe Feyza Serbest, Yağmur Gül, Zeynep Sude Turan.

The requirements are in the RAD document in [`docs/`](docs/).

## Requirements

- Java 17 or later (JDK)
- JavaFX 17 or later (the SDK from <https://openjfx.io>). On Ubuntu the package `openjfx` also works.
- Windows, macOS or Linux. No network connection and no other library is needed.

## Build and run

Run the commands in the root folder of the repository. Replace `/path/to/javafx/lib` with the
`lib` folder of your JavaFX SDK (on Ubuntu: `/usr/share/openjfx/lib`).

Linux and macOS:

```
javac --module-path /path/to/javafx/lib --add-modules javafx.controls,javafx.fxml -d out vrscb/model/*.java vrscb/views/*.java
java  --module-path /path/to/javafx/lib --add-modules javafx.controls,javafx.fxml -cp out vrscb.views.MainApp
```

Windows (Command Prompt):

```
javac --module-path "C:\path\to\javafx\lib" --add-modules javafx.controls,javafx.fxml -d out vrscb\model\*.java vrscb\views\*.java
java  --module-path "C:\path\to\javafx\lib" --add-modules javafx.controls,javafx.fxml -cp out vrscb.views.MainApp
```

The pictures are loaded from `vrscb/assets`, so start the program from the root folder of the
repository.

### Visual Studio Code

Set the environment variable `PATH_TO_FX` to the `lib` folder of JavaFX and open the repository
folder. The launch configuration `MainApp` in `.vscode/launch.json` starts the program.

## Tests

The tests are plain Java programs, JUnit is not needed. Run them in the root folder:

```
javac -d out vrscb/model/*.java vrscb/tests/*.java
java -cp out vrscb.tests.PlantTests
java -cp out vrscb.tests.GardenIntegrationTests
java -cp out vrscb.tests.GardenManagementTests
```

Each program prints `Passed: N  Failed: 0` when everything is fine.

- `PlantTests`: growth, health, pests and harvest of the plants (Tables 3-1 to 3-3).
- `GardenIntegrationTests`: plants together with beds, soil, clock, weather and tools.
- `GardenManagementTests`: beds and capacities, weather settings and their distribution,
  simulation clock and speeds, and the gardening tools with their error cases.

## Project structure

```
docs/            RAD document
vrscb/model/     simulation: backyard, raised beds, soil, clock, weather, tools, plants, pests
vrscb/views/     JavaFX user interface
vrscb/tests/     tests
vrscb/assets/    pictures and icons
```

All numbers of the simulation (growth days, yields, weather, health, pests, tool effects) are in
one place, `vrscb/model/Config.java` (Tables 3-1, 3-2 and 3-3 of the RAD). Random weather and
pests use one shared `Random`, so a run can be repeated with a fixed seed.

## References

The agricultural sources of the growth and yield values are listed in the RAD document (reference [7]).
