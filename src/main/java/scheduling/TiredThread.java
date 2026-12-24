package scheduling;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public class TiredThread extends Thread implements Comparable<TiredThread> {

    private static final Runnable POISON_PILL = () -> {}; // Special task to signal shutdown

    private final int id; // Worker index assigned by the executor
    private final double fatigueFactor; // Multiplier for fatigue calculation

    private final AtomicBoolean alive = new AtomicBoolean(true); // Indicates if the worker should keep running

    // Single-slot handoff queue; executor will put tasks here
    private final BlockingQueue<Runnable> handoff = new ArrayBlockingQueue<>(1);

    private final AtomicBoolean busy = new AtomicBoolean(false); // Indicates if the worker is currently executing a task

    private final AtomicLong timeUsed = new AtomicLong(0); // Total time spent executing tasks
    private final AtomicLong timeIdle = new AtomicLong(0); // Total time spent idle
    private final AtomicLong idleStartTime = new AtomicLong(0); // Timestamp when the worker became idle

    // Called after each task, once timeUsed is updated, so the executor sees the worker's current fatigue
    private final Consumer<TiredThread> onTaskDone;

    public TiredThread(int id, double fatigueFactor) {
        this(id, fatigueFactor, null);
    }

    public TiredThread(int id, double fatigueFactor, Consumer<TiredThread> onTaskDone) {
        this.id = id;
        this.fatigueFactor = fatigueFactor;
        this.onTaskDone = onTaskDone;
        this.idleStartTime.set(System.nanoTime());
        setName(String.format("FF=%.2f", fatigueFactor));
    }

    public int getWorkerId() {
        return id;
    }

    public double getFatigue() {
        return fatigueFactor * timeUsed.get();
    }

    public boolean isBusy() {
        return !handoff.isEmpty() || busy.get();
    }

    public long getTimeUsed() {
        return timeUsed.get();
    }

    public long getTimeIdle() {
        return timeIdle.get();
    }

    /**
     * Assign a task to this worker.
     * This method is non-blocking: if the worker is not ready to accept a task,
     * it throws IllegalStateException.
     */
    public void newTask(Runnable task) {
       
        if (!handoff.offer(task)) {
            throw new IllegalStateException("Worker queue is full");
        }
         busy.set(true); 
        }
         


    /**
     * Request this worker to stop after finishing current task.
     * Inserts a poison pill so the worker wakes up and exits.
     */
    public void shutdown() {
        try{
            this.handoff.put(POISON_PILL);
            } catch(InterruptedException e){
                this.interrupt();
            }
            
        }
    

    @Override
  
public void run() {
    try {
        while (!isInterrupted()) {
            Runnable task = handoff.take();

            long startWork = System.nanoTime();
            timeIdle.addAndGet(startWork - idleStartTime.get());

            if (task == POISON_PILL) {
                break;
            }

            try {
                busy.set(true);
                task.run(); 
            } catch (Throwable t) {
                
                System.err.println("Worker thread " + id + " caught an exception: " + t.getMessage());
            } finally {
                long endWork = System.nanoTime();
                timeUsed.addAndGet(endWork - startWork);
                idleStartTime.set(endWork);
                busy.set(false);
            }
            if (onTaskDone != null) {
                onTaskDone.accept(this);
            }
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
     @Override
    public int compareTo(TiredThread o) {
        return Double.compare(this.getFatigue(), o.getFatigue());
    }
}