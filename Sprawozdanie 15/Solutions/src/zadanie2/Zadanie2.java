package zadanie2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.PriorityBlockingQueue;

public class Zadanie2 {

    static class SyncElevator {
        private int currentFloor = 0;

        public synchronized void ride(String user, int from, int to) throws InterruptedException {
            Thread.sleep(Math.abs(currentFloor - from) * 15L + Math.abs(to - from) * 20L);
            currentFloor = to;
            System.out.println("  [Winda-Sync] " + user + " przejechal z " + from + " na " + to);
        }
    }

    static class SyncPrinter {
        public synchronized void print(String user, String doc) throws InterruptedException {
            Thread.sleep(80);
            System.out.println("  [Drukarka-Sync] " + user + " wydrukowal: " + doc);
        }
    }

    static class PriorityTask implements Runnable, Comparable<PriorityTask> {
        final int priority;
        final Runnable action;

        PriorityTask(int priority, Runnable action) {
            this.priority = priority;
            this.action = action;
        }

        @Override
        public void run() {
            action.run();
        }

        @Override
        public int compareTo(PriorityTask other) {
            return Integer.compare(other.priority, this.priority);
        }
    }

    static class ActiveWorker {
        private final PriorityBlockingQueue<PriorityTask> queue = new PriorityBlockingQueue<>();
        private final Thread worker;

        ActiveWorker(String name) {
            worker = new Thread(() -> {
                try {
                    while (true) {
                        PriorityTask task = queue.take();
                        if (task.priority < 0) break;
                        task.run();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, name);
            worker.start();
        }

        public Future<String> submit(int priority, java.util.concurrent.Callable<String> work) {
            CompletableFuture<String> future = new CompletableFuture<>();
            queue.put(new PriorityTask(priority, () -> {
                try {
                    future.complete(work.call());
                } catch (Exception e) {
                    future.completeExceptionally(e);
                }
            }));
            return future;
        }

        public void stop() throws InterruptedException {
            queue.put(new PriorityTask(-1, () -> {}));
            worker.join();
        }
    }

    static class ActiveElevator {
        private final ActiveWorker active = new ActiveWorker("Winda-AO");
        private int floor = 0;

        public Future<String> ride(String user, int from, int to, int priority) {
            return active.submit(priority, () -> {
                Thread.sleep(Math.abs(floor - from) * 15L + Math.abs(to - from) * 20L);
                floor = to;
                String msg = "  [Winda-AO | priorytet=" + priority + "] " + user + ": " + from + " -> " + to;
                System.out.println(msg);
                return msg;
            });
        }

        public void stop() throws InterruptedException {
            active.stop();
        }
    }

    static class ActivePrinter {
        private final ActiveWorker active = new ActiveWorker("Drukarka-AO");

        public Future<String> print(String user, String doc, int priority) {
            return active.submit(priority, () -> {
                Thread.sleep(80);
                String msg = "  [Drukarka-AO | priorytet=" + priority + "] " + user + " -> " + doc;
                System.out.println(msg);
                return msg;
            });
        }

        public void stop() throws InterruptedException {
            active.stop();
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("a) Winda - metody synchronized:");
        SyncElevator syncElevator = new SyncElevator();
        Thread[] riders = {
                new Thread(() -> runQuiet(() -> syncElevator.ride("Ala", 0, 5))),
                new Thread(() -> runQuiet(() -> syncElevator.ride("Jan", 2, 7))),
                new Thread(() -> runQuiet(() -> syncElevator.ride("Ola", 6, 1)))
        };
        for (Thread t : riders) t.start();
        for (Thread t : riders) t.join();

        System.out.println("\na) Winda - Aktywny Obiekt z priorytetami (wyzsza liczba = wyzszy priorytet):");
        ActiveElevator activeElevator = new ActiveElevator();
        List<Future<String>> rideFutures = new ArrayList<>();
        rideFutures.add(activeElevator.ride("Piotr", 0, 6, 1));
        rideFutures.add(activeElevator.ride("Marek", 2, 4, 1));
        rideFutures.add(activeElevator.ride("VIP", 5, 0, 10));
        rideFutures.add(activeElevator.ride("Anna", 1, 3, 5));
        for (Future<String> f : rideFutures) f.get();
        activeElevator.stop();

        System.out.println("\nb) Drukarka - metody synchronized:");
        SyncPrinter syncPrinter = new SyncPrinter();
        Thread[] printers = {
                new Thread(() -> runQuiet(() -> syncPrinter.print("User-1", "Umowa.pdf"))),
                new Thread(() -> runQuiet(() -> syncPrinter.print("User-2", "Raport.pdf"))),
                new Thread(() -> runQuiet(() -> syncPrinter.print("User-3", "Notatki.pdf")))
        };
        for (Thread t : printers) t.start();
        for (Thread t : printers) t.join();

        System.out.println("\nb) Drukarka - Aktywny Obiekt z priorytetami:");
        ActivePrinter activePrinter = new ActivePrinter();
        List<Future<String>> printFutures = new ArrayList<>();
        printFutures.add(activePrinter.print("Jan", "Archiwum.pdf", 1));
        printFutures.add(activePrinter.print("Kasia", "Tekst.pdf", 3));
        printFutures.add(activePrinter.print("Dziekan", "Protokol_PILNE.pdf", 10));
        printFutures.add(activePrinter.print("Tomek", "Faktura.pdf", 5));
        for (Future<String> f : printFutures) f.get();
        activePrinter.stop();
    }

    interface CheckedRunnable { void run() throws Exception; }

    private static void runQuiet(CheckedRunnable r) {
        try { r.run(); } catch (Exception e) { Thread.currentThread().interrupt(); }
    }
}
