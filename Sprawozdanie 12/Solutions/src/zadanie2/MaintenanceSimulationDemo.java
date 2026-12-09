package zadanie2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public class MaintenanceSimulationDemo {

    static final class FailureReport {
        static final FailureReport SHUTDOWN_PILL = new FailureReport(-1, -1, "KONIEC");

        private final int reportId;
        private final int residentId;
        private final String issue;

        FailureReport(int reportId, int residentId, String issue) {
            this.reportId = reportId;
            this.residentId = residentId;
            this.issue = issue;
        }

        @Override
        public String toString() {
            return String.format("#%d (Mieszkanie %d: %s)", reportId, residentId, issue);
        }
    }

    static final class SimulationConfig {
        final String name;
        final int residentCount;
        final int checkIntervalMs;
        final double failureProbability;
        final int minRepairMs;
        final int maxRepairMs;
        final int queueCapacity;
        final long durationMs;

        SimulationConfig(String name, int residentCount, int checkIntervalMs, double failureProbability,
                         int minRepairMs, int maxRepairMs, int queueCapacity, long durationMs) {
            this.name = name;
            this.residentCount = residentCount;
            this.checkIntervalMs = checkIntervalMs;
            this.failureProbability = failureProbability;
            this.minRepairMs = minRepairMs;
            this.maxRepairMs = maxRepairMs;
            this.queueCapacity = queueCapacity;
            this.durationMs = durationMs;
        }
    }

    static final class Resident implements Runnable {
        private static final String[] ISSUES = {
                "wyciek wody", "brak napiecia", "nieszczelne okno", "awaria domofonu", "niedrozny odplyw"
        };

        private final int id;
        private final SimulationConfig config;
        private final BlockingQueue<FailureReport> queue;
        private final AtomicInteger reportCounter;
        private final AtomicInteger submittedCount;

        Resident(int id, SimulationConfig config, BlockingQueue<FailureReport> queue,
                 AtomicInteger reportCounter, AtomicInteger submittedCount) {
            this.id = id;
            this.config = config;
            this.queue = queue;
            this.reportCounter = reportCounter;
            this.submittedCount = submittedCount;
        }

        @Override
        public void run() {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            try {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(config.checkIntervalMs);
                    if (rnd.nextDouble() < config.failureProbability) {
                        int num = reportCounter.incrementAndGet();
                        String desc = ISSUES[rnd.nextInt(ISSUES.length)];
                        FailureReport report = new FailureReport(num, id, desc);
                        boolean fullBeforePut = queue.remainingCapacity() == 0;
                        if (fullBeforePut) {
                            System.out.printf("[Mieszkaniec %d] Kolejka pelna (%d) - oczekiwanie na zgloszenie %s%n",
                                    id, config.queueCapacity, report);
                        }
                        queue.put(report);
                        submittedCount.incrementAndGet();
                        System.out.printf("[Mieszkaniec %d] Zgloszono awarie: %s | w kolejce: %d%n",
                                id, report, queue.size());
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    static final class MaintenanceWorker implements Runnable {
        private final SimulationConfig config;
        private final BlockingQueue<FailureReport> queue;
        private final AtomicInteger repairedCount;

        MaintenanceWorker(SimulationConfig config, BlockingQueue<FailureReport> queue,
                          AtomicInteger repairedCount) {
            this.config = config;
            this.queue = queue;
            this.repairedCount = repairedCount;
        }

        @Override
        public void run() {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            try {
                while (true) {
                    if (queue.isEmpty()) {
                        System.out.println("[Konserwator] Brak zgloszen - oczekiwanie na kolejce...");
                    }
                    FailureReport report = queue.take();
                    if (report == FailureReport.SHUTDOWN_PILL) {
                        break;
                    }
                    int repairTime = config.minRepairMs == config.maxRepairMs
                            ? config.minRepairMs
                            : rnd.nextInt(config.minRepairMs, config.maxRepairMs + 1);
                    System.out.printf("[Konserwator] Rozpoczeto naprawe %s (czas: %d ms)%n",
                            report, repairTime);
                    Thread.sleep(repairTime);
                    repairedCount.incrementAndGet();
                    System.out.printf("[Konserwator] Naprawiono %s | pozostalo w kolejce: %d%n",
                            report, queue.size());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Symulacja konserwatora budynku z wykorzystaniem BlockingQueue\n");

        List<SimulationConfig> scenarios = List.of(
                new SimulationConfig("Scenariusz 1: Niska czestotliwosc awarii",
                        3, 300, 0.25, 100, 300, 10, 1800),
                new SimulationConfig("Scenariusz 2: Srednie obciazenie budynku",
                        5, 220, 0.50, 150, 400, 10, 2000),
                new SimulationConfig("Scenariusz 3: Wysokie obciazenie i maly bufor",
                        7, 150, 0.75, 300, 600, 4, 2000)
        );

        for (SimulationConfig cfg : scenarios) {
            runScenario(cfg);
        }
    }

    private static void runScenario(SimulationConfig cfg) throws InterruptedException {
        System.out.printf("=== %s ===%n", cfg.name);
        System.out.printf("Parametry: osoby=%d, odstep=%d ms, p=%.2f, naprawa=%d-%d ms, bufor=%d%n",
                cfg.residentCount, cfg.checkIntervalMs, cfg.failureProbability,
                cfg.minRepairMs, cfg.maxRepairMs, cfg.queueCapacity);

        BlockingQueue<FailureReport> queue = new LinkedBlockingQueue<>(cfg.queueCapacity);
        AtomicInteger reportCounter = new AtomicInteger(0);
        AtomicInteger submittedCount = new AtomicInteger(0);
        AtomicInteger repairedCount = new AtomicInteger(0);

        Thread maintainer = new Thread(
                new MaintenanceWorker(cfg, queue, repairedCount), "Konserwator");
        maintainer.start();

        List<Thread> residents = new ArrayList<>();
        for (int i = 1; i <= cfg.residentCount; i++) {
            Thread resident = new Thread(
                    new Resident(i, cfg, queue, reportCounter, submittedCount), "Mieszkaniec-" + i);
            residents.add(resident);
            resident.start();
        }

        Thread.sleep(cfg.durationMs);

        for (Thread resident : residents) {
            resident.interrupt();
        }
        for (Thread resident : residents) {
            resident.join();
        }

        queue.put(FailureReport.SHUTDOWN_PILL);
        maintainer.join();

        System.out.printf("Podsumowanie [%s]: zgloszono=%d, naprawiono=%d, w kolejce=%d%n%n",
                cfg.name, submittedCount.get(), repairedCount.get(), queue.size());
    }
}
