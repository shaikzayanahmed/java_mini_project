# VoltGrid EV — Charging Station Network & Load Balancer

A **Core Java** mini-project for **1BCS305: Object Oriented Programming with Java**, built with **zero external Java frameworks** (`com.sun.net.httpserver.HttpServer` + Core Java 21) and paired with an interactive **Three.js 3D Web Dashboard** and **Interactive CLI**.

![VoltGrid EV 3D Dashboard](docs/screenshot.jpg)

---

## Folder Structure

```text
java_mini_project/
├── backend/
│   ├── src/com/evnetwork/
│   │   ├── Main.java                 # Entry point (--cli or HTTP Web Server)
│   │   ├── model/                    # Vehicle & Charger hierarchies, ChargingBay, ChargingSession
│   │   ├── interfaces/               # Billable & Chargeable (default, static, private methods)
│   │   ├── exception/                # Custom exceptions (GridOverload, BayOccupied, etc.)
│   │   ├── service/                  # EvNetworkService (2D bay grid), GridLoadBalancer (synchronized)
│   │   ├── concurrency/              # ChargingWorker (Thread + priorities), SimulationManager (isAlive/join)
│   │   ├── cli/                      # InteractiveCli (console menu)
│   │   └── server/                   # EvHttpServer & JsonHelper (built-in Java HTTP server)
│   └── out/                          # Compiled .class files (auto-generated, gitignored)
├── web/                              # Optional 3D Web Frontend (HTML/CSS/JS + Three.js)
│   ├── index.html
│   ├── styles.css
│   ├── app.js
│   └── scene3d.js
└── docs/
    ├── EV_Charging_Network_Syllabus_Report.pdf
    ├── OOP_with_JAVA_2026_syllabus.pdf
    └── screenshot.jpg
```

---

## What You Need to Download

No Maven, Gradle, Node.js, or external JARs are required. You only need:

1. **Java Development Kit (JDK 17 or 21 LTS)**
   - Download **Eclipse Temurin JDK 21** (or Oracle JDK 21): https://adoptium.net/
   - Verify installation:
     ```powershell
     java -version
     javac -version
     ```
2. **Git** *(only if cloning the repository)*
   - Download: https://git-scm.com/downloads
3. **Modern Web Browser** *(Chrome, Edge, or Firefox with WebGL enabled for the 3D view; internet access loads Three.js `0.160.0` from `unpkg.com`)*

---

## How to Build & Launch

### 1. Clone the Repository
```powershell
git clone https://github.com/shaikzayanahmed/java_mini_project.git
cd java_mini_project
```

### 2. Compile the Java Backend

**Windows (PowerShell):**
```powershell
New-Item -ItemType Directory -Force -Path backend\out | Out-Null
$files = Get-ChildItem -Path backend\src -Filter *.java -Recurse | ForEach-Object { $_.FullName }
javac -d backend\out $files
```

**macOS / Linux (Bash):**
```bash
mkdir -p backend/out
javac -d backend/out $(find backend/src -name "*.java")
```

### 3. Launch Mode A — Java Backend + 3D Web Dashboard
```powershell
java -cp backend\out com.evnetwork.Main
```
Open **`http://localhost:8080`** in your browser:
- **3D Station Tab:** Orbit/zoom around the 3 solar-canopy stations (12 bays). Click any free bay to plug in an EV, or click a charging EV to unplug & bill.
- **Peak-Load Threading Demo (10 Threads):** Launches 10 concurrent `ChargingWorker` threads competing for the `350 kW` grid cap, showing `MAX_PRIORITY` scheduling and `GridOverloadException` handling in real time.
- **2D Bays / Plug In / Simulation & Logs / Receipts:** Dedicated tabs for uncluttered control and inspection.

### 4. Launch Mode B — Interactive Console (CLI)
```powershell
java -cp backend\out com.evnetwork.Main --cli
```
Provides an interactive terminal menu to inspect the 2D station-bay grid, plug in/unplug vehicles, toggle off-peak tariffs, run the concurrent thread simulation, and view receipts/logs.

---

## Syllabus Coverage (`1BCS305`)

| Module | Topics Covered in Backend | Key Files |
| :--- | :--- | :--- |
| **1. Overview of Java** | 2D & 1D arrays, type promotion, explicit casting, `switch`, `for`, `for-each`, `while`, `continue`, `return` | `EvNetworkService.java`, `Vehicle.java`, `ChargingSession.java` |
| **2. Classes & Objects** | Constructors, `this`, method overloading, objects as params/returns, `static`, `final`, access modifiers | `Vehicle.java`, `Charger.java`, `EvNetworkService.java` |
| **3. Inheritance & Interfaces** | Multilevel inheritance (`Vehicle -> FourWheelerEV -> SedanEV/SuvEV` & `Charger -> DCFastCharger -> UltraFastCharger`), `super`, abstract classes, `default`/`static`/`private` interface methods | `model/*.java`, `Billable.java`, `Chargeable.java` |
| **4. Packages & Exceptions** | Modular packages, package-private/`protected` access, custom exceptions, `throw`/`throws`, multi-catch, nested `try-catch-finally` | `exception/*.java`, `EvNetworkService.java` |
| **5. Multithreading** | `Thread` subclass, `Thread.MAX_PRIORITY`, `isAlive()`, `join()`, `synchronized` grid load balancer & bays | `ChargingWorker.java`, `SimulationManager.java`, `GridLoadBalancer.java` |

For a detailed code-level walkthrough, see [`docs/EV_Charging_Network_Syllabus_Report.pdf`](docs/EV_Charging_Network_Syllabus_Report.pdf).
