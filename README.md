# ParcelHub: Multi-Carrier Parcel Shipping & Returns Platform

Design Patterns Projects 2026, **Project 2**. This is a Java Swing desktop app. Sellers use it to compare three simulated couriers (FastEx, SwiftPost and EcoShip), create and consolidate shipments, print labels, book pickups, track parcels and handle returns and claims.

**17 GoF patterns** are integrated into real workflows: Singleton, Factory Method, Abstract Factory, Builder, Prototype, Adapter, Bridge, Composite, Decorator, Facade, Proxy, Strategy, State, Observer, Command, Chain of Responsibility and Template Method.

## Run
* GUI: `java -jar ParcelHub.jar` (Java 11 or newer), or `run.sh` / `run.bat`
* Pattern scenarios (console): `scenarios.sh` / `scenarios.bat`
* Rebuild: `build.sh` / `build.bat`
* IDE: mark `src` as the sources root and run `com.parcelhub.app.Main`

Demo logins: `merchant/merchant123`, `dispatch/dispatch123`, `customer/customer123`, `admin/admin1234` (and `merchant2/merchant456`, `customer2/customer456`).

## Contents
* `src/`: source, one package per module (see the documentation, section 6)
* `docs/DOCUMENTATION.pdf` (and `.md`): module-to-rubric mapping, the **pattern matrix** (pattern, design problem, participating classes, usage scenario, benefit/trade-off), a runnable scenario for each pattern, a demo storyline and screenshots
* `docs/uml/ParcelHub_UML_main.*`: main class diagram
* `docs/uml/patterns/`: one diagram per pattern with all concrete participants (DOT sources plus `generate_uml.py`)
* `src/com/parcelhub/app/ScenarioRunner.java`: runnable scenario per pattern with checks
