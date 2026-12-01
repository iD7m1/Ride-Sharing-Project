\# RideFlow — Ride-Sharing Management System



A Java-based ride-sharing management system developed for the \*\*CSC212 — Data Structures\*\* course.



The system uses Binary Search Trees (BSTs) to manage riders, drivers, rides, schedules, and search operations. It provides both a Command-Line Interface (CLI) and a Graphical User Interface (GUI).



\## Features



\- Rider and driver management.

\- Private and shared ride scheduling.

\- Schedule conflict detection.

\- Driver availability search.

\- Ride cancellation and cascade deletion.

\- Chronological schedule retrieval.

\- BST statistics and search performance analysis.

\- Interactive dashboard with system statistics.

\- Input validation and error handling.

\- Initial data loading from CSV files.



\## Technologies



| Technology | Purpose |

|---|---|

| Java 21 | Core application |

| JavaFX 21 | Graphical user interface |

| FXML | GUI layout |

| CSS | GUI styling |

| Apache Maven | Build and dependency management |

| Maven Wrapper | Automatic Maven setup |

| CSV | Initial data storage |



\## Requirements



\- JDK 21 or newer.

\- Internet connection for the initial dependency downloads.



Maven and JavaFX do not need to be installed manually. The included Maven Wrapper handles the required downloads.



\## Getting Started



Clone the repository:



```bash

git clone https://github.com/iD7m1/Ride-Sharing-Project.git

cd Ride-Sharing-Project

```



\### Running the GUI



Windows (CMD):



```cmd

mvnw.cmd javafx:run

```



Windows (PowerShell):



```powershell

.\\mvnw.cmd javafx:run

```



Linux / macOS:



```bash

./mvnw javafx:run

```



\### Running the CLI



Windows (CMD):



```cmd

mvnw.cmd compile exec:java

```



Windows (PowerShell):



```powershell

.\\mvnw.cmd compile exec:java

```



Linux / macOS:



```bash

./mvnw compile exec:java

```



\### Running from IntelliJ IDEA



1\. Open the project directory in IntelliJ IDEA.

2\. Import the project as a Maven project.

3\. Select JDK 21 or newer.

4\. Wait for Maven dependencies to finish downloading.

5\. Run `Main.java` for the CLI or `GuiMain.java` for the GUI.



\## Project Structure



```text

Ride-Sharing-Project/

├── .mvn/

├── csv/

│   ├── riders\_100.csv

│   ├── drivers\_30.csv

│   └── rides\_40.csv

├── doc/

├── resources/

│   ├── css/

│   └── fxml/

├── src/

│   ├── datastructures/

│   ├── interfaces/

│   ├── model/

│   ├── system/

│   ├── gui/

│   │   ├── controllers/

│   │   ├── icons/

│   │   ├── navigation/

│   │   ├── util/

│   │   ├── AppContext.java

│   │   ├── GuiMain.java

│   │   └── RideFlowApp.java

│   └── Main.java

├── .gitattributes

├── .gitignore

├── mvnw

├── mvnw.cmd

├── pom.xml

└── README.md

```



\## Graphical User Interface



The GUI consists of seven main pages:



| Page | Description |

|---|---|

| Dashboard | System overview and statistics |

| Riders | Rider management and search |

| Drivers | Driver management and search |

| Rides | Ride scheduling, search and cancellation |

| Schedules | Rider and driver schedules |

| Availability | Available driver search |

| Analytics | BST statistics and search performance |



\## Data Structures



The system implements custom Binary Search Trees and linked lists.



Nine primary BST indexes are maintained:



| Index | Key |

|---|---|

| Riders by ID | Integer |

| Riders by Name | String |

| Riders by Home City | String |

| Drivers by ID | Integer |

| Drivers by Plate | String |

| Drivers by Vehicle Type | VehicleType |

| Rides by ID | Integer |

| Rides by Pickup Location | String |

| Rides by Pickup Time | IDateTime |



Individual schedules and shared ride participants are also managed using BSTs.



\## Initial Dataset



| Dataset | Records |

|---|---:|

| Riders | 100 |

| Drivers | 30 |

| Rides | 40 |



The CSV files are loaded automatically when the application starts.



Changes made during execution are maintained in memory and are not persisted between application sessions.



\## Academic Information



\- \*\*Course:\*\* CSC212 — Data Structures

\- \*\*Project:\*\* Ride-Sharing System

\- \*\*Phase:\*\* 2 — Binary Search Trees



Developed as a university team project for educational purposes.

