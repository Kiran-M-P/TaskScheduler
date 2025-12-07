# Task Scheduler – Low Level Design (LLD)

This repository contains the **low-level design and implementation** of a **Task Scheduler** system in Java.

A **Task Scheduler** manages execution of tasks at predefined times or intervals. It is commonly used to automate jobs like backups, notifications, report generation, and periodic cleanup tasks. :contentReference[oaicite:0]{index=0}  

Examples of schedules:

- Run **once at 8:00 AM**
- Run **every day at midnight**
- Run **every 5 seconds**
- Run **after an initial delay**

The scheduler must execute these tasks reliably and as close as possible to their scheduled time, even under concurrent load. :contentReference[oaicite:1]{index=1}  

---

## 1. Clarifying Requirements

Before designing the classes, we clarify the behavior and constraints of the system. :contentReference[oaicite:2]{index=2}  

### 1.1 Problem Statement

> Design a Task Scheduler system that allows clients to schedule tasks to be executed at a specified time.

### 1.2 Discussion & Assumptions

Key clarifications (as might happen in an interview): :contentReference[oaicite:3]{index=3}  

- **One-time vs recurring tasks?**  
  → Support **both** one-time and recurring tasks (e.g., every 5 seconds).
- **Exact timing?**  
  → A small delay is acceptable; we’re not aiming for strict real-time guarantees.
- **Retries on failure?**  
  → No retries for now, but design should be open to adding them later.
- **Task dependencies?**  
  → Not supported in this version; tasks are independent.
- **Parallel execution?**  
  → Yes, multiple tasks may run concurrently using a pool of worker threads.

### 1.3 Functional Requirements

The system must: :contentReference[oaicite:4]{index=4}  

- Support **one-time tasks**: execute once at a specific future time.
- Support **recurring tasks**: run at a fixed interval (e.g. every 5 seconds).
- Support **initial delay** before first execution.
- Execute tasks at/near their scheduled time.
- Allow **concurrent execution** of tasks via multiple worker threads.

### 1.4 Non-Functional Requirements

The system should: :contentReference[oaicite:5]{index=5}  

- Be **thread-safe**: multiple threads may schedule tasks simultaneously.
- Be **efficient**: should not busy-wait; should sleep / block smartly.
- Be **robust**: long-running tasks must not block execution of others.
- Be **extensible**: allow new scheduling strategies (e.g. CRON-based) without major changes.

---

## 2. Core Entities and Classes

We derive core entities from the requirements by extracting key nouns and responsibilities. :contentReference[oaicite:6]{index=6}  

### 2.1 Task

Represents **a unit of work** to be executed by the scheduler.

- Interface `Task` with a single method, e.g. `void execute()`.
- Concrete implementations:
  - `PrintMessageTask`
  - `DataBackupTask`
  - Any user-defined job

This follows the **Command Pattern**: encapsulating work as an object. :contentReference[oaicite:7]{index=7}  

### 2.2 SchedulingStrategy

Represents **how and when** a task should run next.

- Interface `SchedulingStrategy`
- Examples:
  - `OneTimeSchedulingStrategy`
  - `RecurringSchedulingStrategy`

This follows the **Strategy Pattern** to compute **next execution time** based on current time and possibly `lastExecutionTime`. :contentReference[oaicite:8]{index=8}  

### 2.3 ScheduledTask

A wrapper that bundles:

- `id` (UUID) — unique identifier for each scheduled task
- `task` (`Task`) — the executable work
- `strategy` (`SchedulingStrategy`) — schedule logic
- `nextExecutionTime`
- `lastExecutionTime` (nullable initially)

It implements `Comparable<ScheduledTask>` to sort tasks by `nextExecutionTime` inside a priority queue. :contentReference[oaicite:9]{index=9}  

### 2.4 TaskExecutionObserver

Observer for **task lifecycle events**:

- Task started
- Task completed
- Task failed

Examples:

- `LoggingObserver` — logs events to console/logs
- Could be extended for metrics, notifications, etc.

This uses the **Observer Pattern** between the scheduler and observers. :contentReference[oaicite:10]{index=10}  

### 2.5 TaskSchedulerService

The **central engine** + **Facade** of the system. Responsibilities: :contentReference[oaicite:11]{index=11}  

- Accept new tasks and scheduling strategies
- Wrap them in `ScheduledTask`
- Store in a `PriorityBlockingQueue<ScheduledTask>`
- Manage a pool of worker threads
- Dispatch tasks at the right time
- Notify observers
- Reschedule recurring tasks
- Support graceful shutdown

It is implemented as a **Singleton**, so there is a single scheduler instance in the application.

---

## 3. Designing Classes and Relationships

### 3.1 Task

```java
public interface Task {
    void execute();
}
````

* Concrete tasks implement `execute()` with actual job logic (e.g. print, backup, send email).

### 3.2 ScheduledTask

**Attributes**:

* `UUID id`
* `Task task`
* `SchedulingStrategy strategy`
* `Instant nextExecutionTime`
* `Instant lastExecutionTime`

**Key methods**:

* `updateNextExecutionTime()`
  → Ask `strategy` to compute the next run time.
* `updateLastExecutionTime()`
  → Set `lastExecutionTime` to now.
* `boolean hasMoreExecutions()`
  → For one-time tasks, returns false after first run; recurring may remain true.
* `int compareTo(ScheduledTask other)`
  → Compare by `nextExecutionTime` for priority queue ordering.

Relationship:

* `ScheduledTask` **has a** `Task` and **has a** `SchedulingStrategy`.

### 3.3 TaskSchedulerService

**Key attributes**:

* `static TaskSchedulerService INSTANCE` — Singleton
* `PriorityBlockingQueue<ScheduledTask> taskQueue` — ordered by `nextExecutionTime`
* `List<TaskExecutionObserver> observers`
* `Thread[] workers` — worker thread pool
* `volatile boolean running` — controls lifecycle

**Main methods**:

* `getInstance()` — returns singleton instance
* `initialize(int workerCount)` — create & start worker threads
* `schedule(Task task, SchedulingStrategy strategy)` — add new scheduled task
* `startWorkers()` — internal method to spin up workers
* `runWorker()` — worker loop: pick next task, wait until schedule time, run it
* `execute(ScheduledTask task)` — execute and handle rescheduling + observer notifications
* `addObserver(TaskExecutionObserver observer)` — register lifecycle listeners
* `shutdown()` — interrupt workers and stop scheduler safely

**Relationships**:

* `TaskSchedulerService` **uses** `ScheduledTask`
* It **has a** `PriorityBlockingQueue<ScheduledTask>` and **has a** list of `TaskExecutionObserver`
* It implements a **Producer–Consumer** pattern:

    * `schedule()` → producer (adds to queue)
    * worker threads → consumers (take from queue and execute)

---

## 4. Key Design Patterns

The Task Scheduler LLD intentionally uses multiple patterns:

1. **Command Pattern**

    * `Task` interface and its implementations (`PrintMessageTask`, `DataBackupTask`, etc.)
    * Scheduler (invoker) doesn’t know details of the work.

2. **Strategy Pattern**

    * `SchedulingStrategy` + `OneTimeSchedulingStrategy` + `RecurringSchedulingStrategy`
    * Pluggable scheduling logic chosen at runtime.

3. **Observer Pattern**

    * `TaskSchedulerService` (subject) + `TaskExecutionObserver` (observers)
    * E.g. `LoggingObserver` subscribes to lifecycle events.

4. **Producer–Consumer Pattern**

    * Producers: calls to `schedule()`
    * Consumers: worker threads pulling from `PriorityBlockingQueue`.

5. **Facade Pattern**

    * `TaskSchedulerService` exposes simple APIs: `schedule()`, `initialize()`, `shutdown()`
    * Hides complexity of queues, threads, observers, etc.

6. **Singleton Pattern**

    * `TaskSchedulerService` is a singleton, centralizing all scheduling and thread-pool management.

---

## 5. Implementation Overview (High-Level Java Sketch)

> Note: adjust package names/class names to match your repo.

### 5.1 Task Interface

```java
public interface Task {
    void execute();
}

public class PrintMessageTask implements Task {
    private final String message;

    public PrintMessageTask(String message) {
        this.message = message;
    }

    @Override
    public void execute() {
        System.out.println(Thread.currentThread().getName() + " - " + message);
    }
}
```

### 5.2 SchedulingStrategy Interface

```java
public interface SchedulingStrategy {
    Instant calculateNextExecutionTime(Instant lastExecutionTime);
    boolean hasMoreExecutions(Instant lastExecutionTime);
}
```

**One-time scheduling**:

```java
public class OneTimeSchedulingStrategy implements SchedulingStrategy {
    private final Instant scheduledTime;

    public OneTimeSchedulingStrategy(Instant scheduledTime) {
        this.scheduledTime = scheduledTime;
    }

    @Override
    public Instant calculateNextExecutionTime(Instant lastExecutionTime) {
        return scheduledTime;
    }

    @Override
    public boolean hasMoreExecutions(Instant lastExecutionTime) {
        return lastExecutionTime == null;
    }
}
```

**Recurring scheduling** (fixed interval):

```java
public class RecurringSchedulingStrategy implements SchedulingStrategy {
    private final Duration interval;
    private final Instant firstRunAt;

    public RecurringSchedulingStrategy(Instant firstRunAt, Duration interval) {
        this.firstRunAt = firstRunAt;
        this.interval = interval;
    }

    @Override
    public Instant calculateNextExecutionTime(Instant lastExecutionTime) {
        if (lastExecutionTime == null) {
            return firstRunAt;
        }
        return lastExecutionTime.plus(interval);
    }

    @Override
    public boolean hasMoreExecutions(Instant lastExecutionTime) {
        return true; // infinite recurring, could be extended with end conditions
    }
}
```

*(Exact implementation may vary but follows this design.)*

### 5.3 ScheduledTask

```java
public class ScheduledTask implements Comparable<ScheduledTask> {
    private final UUID id;
    private final Task task;
    private final SchedulingStrategy strategy;
    private Instant nextExecutionTime;
    private Instant lastExecutionTime;

    // constructors & getters omitted

    public void updateNextExecutionTime() {
        this.nextExecutionTime = strategy.calculateNextExecutionTime(lastExecutionTime);
    }

    public void updateLastExecutionTime(Instant time) {
        this.lastExecutionTime = time;
    }

    public boolean hasMoreExecutions() {
        return strategy.hasMoreExecutions(lastExecutionTime);
    }

    @Override
    public int compareTo(ScheduledTask other) {
        return this.nextExecutionTime.compareTo(other.nextExecutionTime);
    }
}
```

### 5.4 TaskSchedulerService (Core Engine)

```java
public class TaskSchedulerService {

    private static final TaskSchedulerService INSTANCE = new TaskSchedulerService();

    private final PriorityBlockingQueue<ScheduledTask> taskQueue = new PriorityBlockingQueue<>();
    private final List<TaskExecutionObserver> observers = new CopyOnWriteArrayList<>();
    private volatile boolean running = false;
    private Thread[] workers;

    private TaskSchedulerService() {}

    public static TaskSchedulerService getInstance() {
        return INSTANCE;
    }

    public synchronized void initialize(int workerCount) {
        if (running) return;
        running = true;
        workers = new Thread[workerCount];
        for (int i = 0; i < workerCount; i++) {
            workers[i] = new Thread(this::runWorker, "scheduler-worker-" + i);
            workers[i].start();
        }
    }

    public void schedule(Task task, SchedulingStrategy strategy) {
        ScheduledTask scheduledTask = new ScheduledTask(
            UUID.randomUUID(), task, strategy
        );
        scheduledTask.updateNextExecutionTime();
        taskQueue.put(scheduledTask);
    }

    private void runWorker() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                ScheduledTask scheduledTask = taskQueue.take();
                Instant now = Instant.now();
                long waitMillis = scheduledTask.getNextExecutionTime().toEpochMilli() - now.toEpochMilli();
                if (waitMillis > 0) {
                    Thread.sleep(waitMillis);
                }
                execute(scheduledTask);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void execute(ScheduledTask scheduledTask) {
        notifyStarted(scheduledTask);
        Instant start = Instant.now();
        try {
            scheduledTask.getTask().execute();
            scheduledTask.updateLastExecutionTime(start);
            notifyCompleted(scheduledTask);

            if (scheduledTask.hasMoreExecutions()) {
                scheduledTask.updateNextExecutionTime();
                taskQueue.put(scheduledTask);
            }
        } catch (Exception e) {
            notifyFailed(scheduledTask, e);
        }
    }

    // Observer registration & notifications omitted for brevity

    public void shutdown() {
        running = false;
        for (Thread worker : workers) {
            worker.interrupt();
        }
    }
}
```

---

## 6. How to Use (Example Flow)

### 6.1 Initialize Scheduler

```java
TaskSchedulerService scheduler = TaskSchedulerService.getInstance();
scheduler.initialize(3); // 3 worker threads
```

### 6.2 Schedule a One-Time Task

```java
Task printHello = new PrintMessageTask("Hello once!");
SchedulingStrategy oneTime = new OneTimeSchedulingStrategy(
        Instant.now().plusSeconds(10)
);
scheduler.schedule(printHello, oneTime);
```

### 6.3 Schedule a Recurring Task

```java
Task printPing = new PrintMessageTask("Ping every 5 seconds");
SchedulingStrategy recurring = new RecurringSchedulingStrategy(
        Instant.now().plusSeconds(5),
        Duration.ofSeconds(5)
);
scheduler.schedule(printPing, recurring);
```

### 6.4 Shutdown

```java
scheduler.shutdown();
```

---

## 7. How to Approach This in an LLD Interview

1. **Start with requirements**

    * Clarify one-time vs recurring, concurrency, delay tolerance, retries, etc.
2. **Identify core entities**

    * `Task`, `SchedulingStrategy`, `ScheduledTask`, `TaskSchedulerService`, `TaskExecutionObserver`.
3. **Define relationships and patterns**

    * Command, Strategy, Observer, Producer–Consumer, Facade, Singleton.
4. **Discuss concurrency**

    * `PriorityBlockingQueue`, worker threads, avoiding busy-waiting.
5. **Sketch APIs and data structures**

    * `schedule(task, strategy)`, internal queue ordered by `nextExecutionTime`.
6. **Talk about extensibility**

    * CRON support, retries, per-task priorities, persistence.

---

## 8. Possible Extensions

* CRON-like scheduling strategies.
* Retry policies with backoff (e.g. exponential retry strategy).
* Task priorities (high/low priority queues).
* Distributed scheduler (backed by DB/Redis).
* Web/API interface for adding/canceling tasks.

---

