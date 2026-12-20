# Virtual Raised-Bed Crop Simulator

A desktop simulation of a backyard with raised beds, written in Java with a JavaFX interface.
The Gardener plants 17 crops, waters, fertilizes and treats them, watches the weather and the
days pass, and harvests the plants. Weather, soil, pests and plant health work together, so the
way the garden is looked after decides the yield.

Course project of CSE443 Object Oriented Analysis and Design, Gebze Technical University.
Team: Ayşe Feyza Serbest, Yağmur Gül, Zeynep Sude Turan.

The requirements are in the RAD document in [`docs/`](docs/).

## Demo

[![Demo video of the Virtual Raised-Bed Crop Simulator](docs/VideoDemo_thumbnail.jpg)](docs/VideoDemo.mp4)

Click the picture to watch the demo video (53 seconds): [`docs/VideoDemo.mp4`](docs/VideoDemo.mp4).

## Requirements

- Java 17 or later (JDK)
- Maven 3.6 or later
- Windows, macOS or Linux. An internet connection is needed the first time Maven downloads JavaFX.

## Build and run

Run from the root folder of the repository. Maven downloads JavaFX and compiles the sources:

```
mvn javafx:run
```

The pictures are loaded from `vrscb/assets`, so start the program from the root folder of the
repository.

### Visual Studio Code

Open the repository folder and allow the Java extension to import the Maven project. The launch
configuration `MainApp` in `.vscode/launch.json` starts the program.

If the program stops with "JavaFX runtime components are missing", download the JavaFX SDK
(version 17 or later) from https://gluonhq.com/products/javafx/ and add this line to the `MainApp`
configuration, with the path of your SDK. Do not commit this change, the path is different on
every computer.

```
"vmArgs": "--module-path \"C:\\javafx-sdk-21.0.9\\lib\" --add-modules javafx.controls,javafx.fxml"
```

If it says "Main class ... isn't unique in the workspace", run **Java: Clean Java Language Server
Workspace** from the command palette (Ctrl+Shift+P) and choose **Reload and delete**.

## Tests

The tests are plain Java programs, JUnit is not needed. Compile them in the root folder:

```
mvn test
```

Then run them. `GardenManagementTests` also tests saving, so it needs the Gson library that Maven
has downloaded. On Windows (PowerShell):

```
java -cp target/classes vrscb.tests.PlantTests
java -cp target/classes vrscb.tests.GardenIntegrationTests
java -cp "target/classes;$env:USERPROFILE/.m2/repository/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar" vrscb.tests.GardenManagementTests
```

On macOS and Linux:

```
java -cp target/classes vrscb.tests.PlantTests
java -cp target/classes vrscb.tests.GardenIntegrationTests
java -cp "target/classes:$HOME/.m2/repository/com/google/code/gson/gson/2.11.0/gson-2.11.0.jar" vrscb.tests.GardenManagementTests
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
