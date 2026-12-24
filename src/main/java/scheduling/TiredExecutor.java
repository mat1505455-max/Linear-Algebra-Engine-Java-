package scheduling;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutor {

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);

    public TiredExecutor(int numThreads) {
        workers = new TiredThread[numThreads];
        for (int i = 0; i < numThreads; i++) {
            workers[i] = new TiredThread(i, Math.random() + 0.5, this::onTaskDone);
            workers[i].start();
            idleMinHeap.add(workers[i]);
        }
    }

    /**
     * Called by a worker after it finishes a task and has updated its own work time.
     * The worker re-enters the heap only now, so the heap orders it by its current fatigue.
     * A PriorityBlockingQueue orders an element when it is inserted, so inserting the worker
     * before its fatigue changed would leave the heap ordered by a stale value.
     */
    private void onTaskDone(TiredThread worker) {
        idleMinHeap.add(worker);
        inFlight.decrementAndGet();
        synchronized (inFlight) {
            inFlight.notifyAll();
        }
    }

    public void submit(Runnable task) {
        TiredThread worker;
        try {
            worker = idleMinHeap.take(); // blocks until some worker is idle
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        inFlight.incrementAndGet();
        try {
            worker.newTask(task); // the worker catches exceptions thrown by the task
        } catch (RuntimeException e) {
            // the task never reached the worker: undo the bookkeeping
            onTaskDone(worker);
            throw e;
        }
    }

    public void submitAll(Iterable<Runnable> tasks) {
        for(Runnable task : tasks){
            submit(task);
        }
        synchronized(inFlight){
            while (inFlight.get()>0) {
                try{
                    inFlight.wait();
                }            
                catch(InterruptedException e){
                Thread.currentThread().interrupt();
                return;
                }
            }
        }
    }

    public void shutdown() throws InterruptedException {
        for(TiredThread worker : workers){
            try{
            worker.shutdown();
            } catch (Exception e){}
        }
        for(TiredThread worker : workers){
            worker.join();
        }
    }

    public synchronized String getWorkerReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("--- Worker Report ---\n");
    
        for (TiredThread w : workers) {
            sb.append("ID: ");
            sb.append(w.getWorkerId());
            sb.append(" | Fatigue: ");
            sb.append(w.getFatigue());
            sb.append(" | Work: ");
            sb.append(w.getTimeUsed() / 1000000);
            sb.append("ms | Idle: ");
            sb.append(w.getTimeIdle() / 1000000);
            sb.append("ms\n");
        }
    return sb.toString();
    }
}
