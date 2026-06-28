At github.com/Haunt420/sneakmapx there is a nerfed copy of a gui based nmap workstation app I had made for android.
By nerfed I mean its missing the actual functionality, and instead has only visual simulations of the actual intended functions. Below is a features list and overall guide to its code and intended function.  Your job is to finish any unfinished work, and replace any and all simulation with functioning features. 

Remember, this is to be an nmap gui wrapper which contains 100% functionality of nmap, along with a suite of added synergistic tools and add-ons. 


# NetInsight - Feature and Functionality Specification

This document provides a comprehensive breakdown of all features and capabilities coded into the **NetInsight** application so far. Features are classified under three implementation maturity statuses: **Completed**, **Partially Completed**, and **Placeholders/Simulations**.

---

## 1. Completed Features

These features are fully implemented, structurally sound, error-free, compile successfully, and are integrated into the core architecture of the application.

### A. Modular Data Analysis & Executable Pipeline (`com.example.analysis`)
A robust, decoupled background processor designed to bundle, execute, stream, and parse binary data-processing tools locally.
*   **BinaryAssetManager:**
    *   Verifies, extracts, and caches local ARM64 binary utilities (such as a compiled command-line parser) from Android Assets to the private `filesDir`.
    *   Implements checksum/size matching with the original asset package.
    *   Automatically repairs and enforces file executable permissions (`setExecutable(true, false)`).
    *   Executes fully on non-blocking `Dispatchers.IO` threads.
*   **CommandLineRunner:**
    *   Uses `ProcessBuilder` to safely launch local system processes.
    *   Spawns dedicated coroutines on `Dispatchers.IO` to stream standard output (`stdout`) and standard error (`stderr`) streams line-by-line using a callback-based `Flow`.
    *   Ensures clean resource closing, process destruction, and handles coroutine cancellation gracefully.
*   **XmlAnalysisParser:**
    *   An efficient, low-memory, event-driven pull parser utilizing Android's `XmlPullParser`.
    *   Strictly extracts IP addresses, port IDs, protocols, active states, and service identification names from XML formatted output files.
*   **AnalysisPipeline:**
    *   Unifies `BinaryAssetManager`, `CommandLineRunner`, and `XmlAnalysisParser` into a reactive data streaming pipeline.
    *   Accumulates output streams and translates process exit codes into state events (`Started`, `Result`, `Error`).

### B. Background Execution Engine & Notifications
*   **AnalysisService & NmapForegroundService:**
    *   Fully declared in the `AndroidManifest.xml` as standard Android background services of type `dataSync`.
    *   Showcases sticky ongoing foreground notifications alerting users of background data analysis progress.
    *   Exposes reactive `StateFlow` state streams to communicate real-time state changes directly to the UI layer.

### C. Local Database & Persistence Layer (`com.gmap.data`)
*   **Room Database (`NetDatabase`):**
    *   A fully implemented local SQLite database managed via Room.
    *   Features tables and relationships for **Scans**, **Hosts**, and **Ports**.
*   **Data Access Object (`NetDao`):**
    *   Enforces reactive data-flow by exposing database queries as Kotlin asynchronous `Flow` streams.
    *   Provides automatic cascade deletes and bulk insert mechanics to store real-world discoveries.

### D. Advanced Topology Visualizer & Physics Engine
*   **Force-Directed Graph Simulator:**
    *   Renders network relationships on a custom Jetpack Compose `Canvas`.
    *   Computes electrostatic repulsion forces, spring/attraction forces along network edges, and kinetic damping frame-by-frame on a high-performance rendering loop.
    *   Supports dynamic node creation: nodes drift apart, self-stabilize, and dynamically adjust positions when new elements populate the local Room database.
*   **Interactive Controls:**
    *   Includes gesture listeners for panning, multi-touch zooming, pinch scaling, and single-tap node selection.
    *   Provides high-fidelity visuals showing OS logos, connection vectors, active diagnostic signals, and distinct colored states for gateways, switches, and client workstations.

---

## 2. Partially Completed Features

These features have fully-coded frameworks and supporting interfaces, but depend on runtime configurations, user environments, or binary assets to achieve 100% real-world output.

### A. Live Binary Execution
*   **Local Process Invocation:**
    *   The `AnalysisPipeline` and `CommandLineRunner` are fully functional and capable of launching any ARM64 binary. However, the exact behavior in the emulator is dependent on executing under compatible system permissions and having target utilities aligned with standard Linux system libraries.
    *   A simulated fallback interface is provided via mock insertion engines to ensure visual UI responsiveness regardless of background system limitations.

### B. Network Target Scope Modification
*   **Input Scope Parsing:**
    *   The interface accepts standard IP, CIDR notations (e.g., `192.168.1.0/24`), and specific target hosts.
    *   The values are dynamically converted into arguments to build active terminal strings, but deep validation check modules (e.g. validating subnet limits) are partially handled by the underlying execution binaries.

---

## 3. Placeholders & Simulated Features

To provide a cohesive, instructive user experience within sandbox restrictions, specific systems utilize high-fidelity simulation engines rather than real-world OS resources.

### A. Comparative Temporal Diff Engine
*   **Topological Diffing:**
    *   Located on the **History & Diff** tab.
    *   The user interface allows selecting two distinct historic scans and running comparison reports.
    *   The comparison logic uses a highly detailed static data visualizer output mapping modifications in discovered ports, OS upgrades, and retired host nodes.

### B. Local simulated Ktor WebSocket Broadcaster
*   **Live Stream Logs:**
    *   Located on the **Handbook & Live Server** tab.
    *   Simulates a live WebSocket-enabled server broadcasting JSON telemetry frames.
    *   Runs on an active coroutine loop generating realistic server logs, heartbeat frames, and network events to educate the user on distributed network telemetry pipelines.

### C. Security Automation & Alerts
*   **Trigger Configurations:**
    *   Includes toggle controls for SSH alerts and HTTP vulnerability triggers.
    *   These function as interface guidelines to demonstrate how real-world IDS systems respond to network topology scans.
