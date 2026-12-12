package zadanie1;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArraySet;

public class Zadanie1 {

    private static final int ITEMS_PER_WRITER = 500;

    static class SyncHashSetWrapper {
        private final Set<Integer> set = new HashSet<>();

        public synchronized void add(int value) {
            set.add(value);
        }

        public synchronized int size() {
            return set.size();
        }

        public synchronized long sum() {
            long total = 0;
            for (int v : set) {
                total += v;
            }
            return total;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("a) HashSet z wlasna synchronizacja (metody synchronized)");
        testCustomHashSet();

        System.out.println("\nb) Collections.synchronizedSet(new HashSet<>())");
        testSet("synchronizedSet", Collections.synchronizedSet(new HashSet<>()), true);

        System.out.println("\nc) ConcurrentSkipListSet");
        testSet("ConcurrentSkipListSet", new ConcurrentSkipListSet<>(), false);

        System.out.println("\nd) CopyOnWriteArraySet");
        testSet("CopyOnWriteArraySet", new CopyOnWriteArraySet<>(), false);
    }

    private static void testCustomHashSet() throws InterruptedException {
        SyncHashSetWrapper wrapper = new SyncHashSetWrapper();
        Thread w1 = new Thread(() -> {
            for (int i = 1; i <= ITEMS_PER_WRITER; i++) wrapper.add(i);
        });
        Thread w2 = new Thread(() -> {
            for (int i = ITEMS_PER_WRITER + 1; i <= 2 * ITEMS_PER_WRITER; i++) wrapper.add(i);
        });
        Thread r1 = new Thread(() -> {
            for (int i = 0; i < 20; i++) wrapper.sum();
        });
        Thread r2 = new Thread(() -> {
            for (int i = 0; i < 20; i++) wrapper.size();
        });

        w1.start(); w2.start(); r1.start(); r2.start();
        w1.join(); w2.join(); r1.join(); r2.join();

        System.out.println("Rozmiar koncowy: " + wrapper.size() + ", suma: " + wrapper.sum());
    }

    private static void testSet(String label, Set<Integer> set, boolean lockOnIterate) throws InterruptedException {
        Thread w1 = new Thread(() -> {
            for (int i = 1; i <= ITEMS_PER_WRITER; i++) set.add(i);
        });
        Thread w2 = new Thread(() -> {
            for (int i = ITEMS_PER_WRITER + 1; i <= 2 * ITEMS_PER_WRITER; i++) set.add(i);
        });

        Runnable readerTask = () -> {
            for (int i = 0; i < 20; i++) {
                long tempSum = 0;
                if (lockOnIterate) {
                    synchronized (set) {
                        for (Integer v : set) tempSum += v;
                    }
                } else {
                    for (Integer v : set) tempSum += v;
                }
                if (tempSum < 0) System.out.println(tempSum);
            }
        };

        Thread r1 = new Thread(readerTask);
        Thread r2 = new Thread(readerTask);

        w1.start(); w2.start(); r1.start(); r2.start();
        w1.join(); w2.join(); r1.join(); r2.join();

        long sum = 0;
        for (Integer v : set) sum += v;
        System.out.println(label + " -> rozmiar koncowy: " + set.size() + ", suma: " + sum);
    }
}
