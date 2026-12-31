# Smart Logistics Management System (Android Studio — Java)

An **MCA Advanced Data Structures (ADS)** project built as a native **Android Studio** application in **Java** + **Material 3** + **SQLite**, featuring custom from-scratch implementations of **7 Advanced Data Structures & Algorithms** with interactive live visualizations.

## Open & Run in Android Studio

1. Clone this repository:
   ```bash
   git clone https://github.com/tusharharnawal/Smart-Logistics-Management-System.git
   ```
2. Open **Android Studio** → **File → Open...** and select the cloned `Smart-Logistics-Management-System` folder.
3. Wait for Gradle Sync to finish (configured for **AGP 8.9.1** / **Gradle 8.11.1** / **compileSdk 36** / **targetSdk 35** / **Java 17**).
4. Start an Android Emulator (API 26+) or connect an Android device with USB debugging enabled.
5. Click **Run ▶** (`app` configuration).

## Database Note
- On Android, the app runs **100% offline with zero setup** using local **SQLite** (`smart_logistics.db`) via `LogisticsDatabaseHelper`.
- A matching **MySQL** reference schema is also included at [`database/smart_logistics_mysql.sql`](database/smart_logistics_mysql.sql) for MCA documentation/viva.

## Custom Advanced Data Structures (`com.smartlogistics.ds`)

| Data Structure | File | Application | Time Complexity |
| :--- | :--- | :--- | :--- |
| **Weighted Graph + Dijkstra's Algorithm** | `WeightedGraph.java` | Shortest delivery route calculation & relaxation trace | `O((V + E) log V)` |
| **Binary Min-Heap** | `MinHeap.java` | Array-based heap backing Dijkstra & urgent scheduling | `insert/extractMin: O(log n)` |
| **Priority Queue** | `ShipmentPriorityQueue.java` | Dispatches critical shipments first (tie-break by deadline) | `enqueue/dequeue: O(log n)` |
| **HashMap (Separate Chaining)** | `ShipmentHashMap.java` | Fast Shipment ID lookup with bucket & microsecond telemetry | `avg O(1)` |
| **Self-Balancing AVL Tree** | `AVLTree.java` | Sorted shipment records with LL/RR/LR/RL rotations | `insert/delete/search: O(log n)` |
| **Singly Linked List** | `ShipmentHistoryLinkedList.java` | Chronological tracking event chain per shipment | `append: O(1)` |
| **FIFO Queue (Linked Nodes)** | `DispatchQueue.java` | Standard pending dispatch processing order | `enqueue/dequeue: O(1)` |

## Application Modules

1. **Dashboard** — KPI cards, Status Bar Chart, Priority Donut Chart, live DS telemetry, urgent shipment preview.
2. **Shipments** — Create/update/delete shipments, exact **O(1) HashMap** ID lookup with bucket stats, **AVL In-Order** and **Min-Heap** sort views, status filters.
3. **Routes** — Interactive hub graph canvas (`DEL`, `JAI`, `AMD`, `KOL`, `MUM`, `HYD`, `BLR`, `CHN`), tappable nodes, **Dijkstra shortest route highlighting**, add/update road edges, step-by-step relaxation trace.
4. **Tracking** — Shipment ID lookup via HashMap, progress indicator, and **Linked List** history node timeline (`NODE 0 -> NODE 1 -> NULL`).
5. **More → Operations & ADS Lab**:
   - **Priority Heap** — Live binary Min-Heap tree canvas + backing array + *Dispatch Urgent* button
   - **Warehouses** — Capacity utilization bars & stock update dialog
   - **Drivers** — Driver roster, availability status toggle, add driver
   - **Customers** — Customer directory & linked shipment IDs
   - **Reports** — Warehouse utilization chart, completion donut chart, CSV export & share
   - **ADS Lab** — Live **AVL Tree** balance-factor canvas & rotation log, **HashMap** bucket chain visualizer, and **FIFO Dispatch Queue** view.

## Run Unit Tests
From Android Studio, right-click `app/src/test/java/com/smartlogistics/DataStructuresTest.java` → **Run 'DataStructuresTest'**, or run:
```powershell
.\gradlew.bat testDebugUnitTest
```
