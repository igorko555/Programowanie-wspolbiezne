package zadanie2;

import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Zadanie2 {

    static class Resident extends Thread {
        private final int id;
        private final BlockingQueue<String> queue;
        private final int checkIntervalMs;
        private final double failureProb;
        private final Random random = new Random();

        Resident(int id, BlockingQueue<String> queue, int checkIntervalMs, double failureProb) {
            this.id = id;
            this.queue = queue;
            this.checkIntervalMs = checkIntervalMs;
            this.failureProb = failureProb;
        }

        @Override
        public void run() {
            try {
                while (!isInterrupted()) {
                    Thread.sleep(checkIntervalMs);
                    if (random.nextDouble() < failureProb) {
                        String report = "Awaria z mieszkania #" + id;
                        queue.put(report);
                        System.out.println("[Mieszkaniec " + id + "] Zgloszono: " + report
                                + " (kolejka=" + queue.size() + ")");
                    }
                }
            } catch (InterruptedException e) {
                interrupt();
            }
        }
    }

    static class Maintainer extends Thread {
        private final BlockingQueue<String> queue;
        private final int minRepairMs;
        private final int maxRepairMs;
        private final Random random = new Random();
        int repairedCount = 0;

        Maintainer(BlockingQueue<String> queue, int minRepairMs, int maxRepairMs) {
            this.queue = queue;
            this.minRepairMs = minRepairMs;
            this.maxRepairMs = maxRepairMs;
        }

        @Override
        public void run() {
            try {
                while (true) {
                    if (queue.isEmpty()) {
                        System.out.println("[Konserwator] Brak zgloszen - czeka...");
                    }
                    String report = queue.take();
                    if ("STOP".equals(report)) {
                        break;
                    }
                    int repairTime = minRepairMs + random.nextInt(maxRepairMs - minRepairMs + 1);
                    System.out.println("[Konserwator] Naprawia: " + report + " (" + repairTime + " ms)");
                    Thread.sleep(repairTime);
                    repairedCount++;
                }
            } catch (InterruptedException e) {
                interrupt();
            }
        }
    }

    private static void runTest(String name, int residentsCount, int checkMs, double prob,
                                int minRepairMs, int maxRepairMs) throws InterruptedException {
        System.out.println("=== " + name + " ===");
        System.out.printf("Osoby=%d, odstep=%d ms, p=%.2f, naprawa=%d-%d ms%n",
                residentsCount, checkMs, prob, minRepairMs, maxRepairMs);

        BlockingQueue<String> queue = new LinkedBlockingQueue<>(5);
        Maintainer maintainer = new Maintainer(queue, minRepairMs, maxRepairMs);
        maintainer.start();

        Resident[] residents = new Resident[residentsCount];
        for (int i = 0; i < residentsCount; i++) {
            residents[i] = new Resident(i + 1, queue, checkMs, prob);
            residents[i].start();
        }

        Thread.sleep(1800);

        for (Resident r : residents) {
            r.interrupt();
        }
        for (Resident r : residents) {
            r.join();
        }

        queue.put("STOP");
        maintainer.join();
        System.out.println("Naprawiono lacznie: " + maintainer.repairedCount + "\n");
    }

    public static void main(String[] args) throws InterruptedException {
        runTest("Test 1 (malo awarii)", 3, 300, 0.30, 100, 300);
        runTest("Test 2 (srednie obciazenie)", 5, 220, 0.55, 150, 350);
        runTest("Test 3 (duzo awarii)", 7, 150, 0.80, 250, 450);
    }
}
