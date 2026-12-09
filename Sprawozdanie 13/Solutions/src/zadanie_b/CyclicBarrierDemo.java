package zadanie_b;

import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ThreadLocalRandom;

class WorkerNode implements Runnable {
    private final int workerId;
    private final int phases;
    private final int[] phaseResults;
    private final CyclicBarrier barrier;

    WorkerNode(int workerId, int phases, int[] phaseResults, CyclicBarrier barrier) {
        this.workerId = workerId;
        this.phases = phases;
        this.phaseResults = phaseResults;
        this.barrier = barrier;
    }

    @Override
    public void run() {
        try {
            for (int phase = 1; phase <= phases; phase++) {
                int workMs = ThreadLocalRandom.current().nextInt(100, 350);
                Thread.sleep(workMs);
                int partialValue = phase * 10 + workerId;
                phaseResults[workerId] = partialValue;
                System.out.printf("[Watek-%d | Faza %d] Obliczona wartosc czastkowa=%d (czas=%d ms) -> czeka na barierze%n",
                        workerId + 1, phase, partialValue, workMs);
                barrier.await();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (BrokenBarrierException e) {
            System.err.println("[Watek-" + (workerId + 1) + "] Bariera przerwana.");
        }
    }
}

public class CyclicBarrierDemo {

    private static final int WORKER_COUNT = 4;
    private static final int PHASES = 3;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Synchronizator CyclicBarrier: wieloetapowe obliczenia cykliczne\n");

        int[] phaseResults = new int[WORKER_COUNT];
        int[] phaseCounter = { 1 };

        CyclicBarrier barrier = new CyclicBarrier(WORKER_COUNT, () -> {
            int sum = 0;
            for (int val : phaseResults) {
                sum += val;
            }
            System.out.printf("--- [Akcja Bariery | Faza %d zakonczona] Suma wynikow czastkowych = %d ---%n%n",
                    phaseCounter[0]++, sum);
        });

        Thread[] workers = new Thread[WORKER_COUNT];
        for (int i = 0; i < WORKER_COUNT; i++) {
            workers[i] = new Thread(new WorkerNode(i, PHASES, phaseResults, barrier), "Worker-" + (i + 1));
            workers[i].start();
        }

        for (Thread worker : workers) {
            worker.join();
        }

        System.out.println("Wszystkie " + PHASES + " fazy obliczen zakonczone pomyslnie.");
    }
}
