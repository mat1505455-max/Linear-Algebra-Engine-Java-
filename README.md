# Linear Algebra Engine (LAE) ☕⚡

[![CI](https://github.com/mat1505455-max/Linear-Algebra-Engine-Java-/actions/workflows/ci.yml/badge.svg)](https://github.com/mat1505455-max/Linear-Algebra-Engine-Java-/actions/workflows/ci.yml)

A robust, multi-threaded Java application designed to perform complex linear algebra computations efficiently. The engine features a custom thread pool implementation, fine-grained synchronization primitives, and a task-scheduling mechanism that optimizes CPU utilization while maintaining strict fairness and preventing resource contention.

---

## 🚀 Key Features & Technical Highlights

- **Custom Thread Pool (`TiredExecutor` & `TiredThread`):** 
  - A custom thread pool rather than `ExecutorService`. Idle workers wait in a min-heap (`PriorityBlockingQueue`) ordered by fatigue, and each task goes to the least-fatigued idle worker. When every worker is busy, `submit` blocks until one is free.
  - Each worker takes tasks through a single-slot `ArrayBlockingQueue`, catches exceptions so a failing task does not kill it, and shuts down on a poison-pill task.
  - `submitAll` waits for a batch to finish with an atomic in-flight counter and `wait()` / `notifyAll()`.
  - Fatigue is work time multiplied by a per-worker factor. Work and idle time are tracked per worker and printed in a worker report.
- **Fine-Grained Concurrency (`SharedMatrix` & `SharedVector`):** 
  - Utilizes `ReentrantReadWriteLock` mechanisms to allow concurrent multi-reader access while ensuring exclusive write safety on shared row/column vectors.
- **Computation Tree Architecture:** Parses structured JSON input files into nested computation nodes, breaking down matrix operations (addition, multiplication, transpose, negation) into discrete parallel tasks.
- **Unit tests and CI:** 44 JUnit tests cover matrix operations, dimension checks, the scheduler and error handling. GitHub Actions runs them on every push.

---

## 🛠️ Architecture Overview

1. **Main Orchestrator (`LinearAlgebraEngine`):** Parses input expressions, manages computation trees, loads matrices into shared memory slots ($M_1$ and $M_2$), and submits vector-level tasks.
2. **Execution Layer:** Distributes tasks among tired worker threads based on real-time fatigue metrics.
3. **Shared Memory Layer:** Safe in-place updates on shared matrix vectors with proper synchronization.

---

## 🔍 Design Notes

**Workers re-enter the heap only after their stats are updated.** A `PriorityBlockingQueue` orders an element when it is inserted and does not re-sort when the element changes later. Workers originally returned to the heap before their work time was added, so the heap ordered them by a stale fatigue value. Workers now report back through a callback after updating their stats, and `TiredThreadTest` checks that the callback sees the updated work time.

---

## ⚙️ Getting Started & Build Instructions

### Prerequisites
- **Java 21** (or compatible)
- **Apache Maven**

### Compilation & Testing
Clone the repository and run the following Maven commands in the root directory:

    # Compile source code
    mvn compile

    # Run unit tests
    mvn test

    # Package into an executable JAR file
    mvn package

### Running the Engine
Execute the packaged JAR file by providing the number of threads, input JSON path, and output JSON path:

    java -jar target/lga-1.0.jar 10 ./input_files/example1.json ./output_files/example1.out.json

---

## 📂 Project Structure

    ├── src/
    │   ├── main/java/       # Core LAE logic, tasks, executor, and shared memory
    │   └── test/java/       # Comprehensive unit tests
    ├── pom.xml              # Maven project configuration and dependencies
    └── README.md