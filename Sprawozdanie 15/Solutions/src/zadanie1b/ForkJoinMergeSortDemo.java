package zadanie1b;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

class MergeSortTask extends RecursiveTask<int[]> {
    private static final long serialVersionUID = 1L;
    private final int[] array;

    MergeSortTask(int[] array) {
        this.array = array;
    }

    @Override
    protected int[] compute() {
        if (array.length <= 1) {
            return array.clone();
        }
        if (array.length == 2) {
            if (array[0] <= array[1]) {
                return new int[] { array[0], array[1] };
            }
            return new int[] { array[1], array[0] };
        }

        int mid = array.length / 2;
        MergeSortTask leftTask = new MergeSortTask(Arrays.copyOfRange(array, 0, mid));
        MergeSortTask rightTask = new MergeSortTask(Arrays.copyOfRange(array, mid, array.length));

        leftTask.fork();
        int[] rightSorted = rightTask.compute();
        int[] leftSorted = leftTask.join();

        return merge(leftSorted, rightSorted);
    }

    private static int[] merge(int[] left, int[] right) {
        int[] result = new int[left.length + right.length];
        int i = 0;
        int j = 0;
        int k = 0;
        while (i < left.length && j < right.length) {
            if (left[i] <= right[j]) {
                result[k++] = left[i++];
            } else {
                result[k++] = right[j++];
            }
        }
        while (i < left.length) {
            result[k++] = left[i++];
        }
        while (j < right.length) {
            result[k++] = right[j++];
        }
        return result;
    }
}

public class ForkJoinMergeSortDemo {

    public static void main(String[] args) {
        System.out.println("Algorytm Fork / Join: sortowanie przez scalanie (prog podzialu > 2)\n");

        int[] sample = { 42, 7, 19, 3, 88, 15, 1, 64, 23, 11, 5, 30 };
        System.out.println("Przyklad przed sortowaniem: " + Arrays.toString(sample));

        int[] large = new int[20_000];
        Random random = new Random(12345L);
        for (int i = 0; i < large.length; i++) {
            large[i] = random.nextInt(100_000);
        }
        int[] expected = large.clone();

        int[] sortedSample;
        int[] sortedLarge;
        long startFj = System.nanoTime();
        try (ForkJoinPool pool = new ForkJoinPool()) {
            sortedSample = pool.invoke(new MergeSortTask(sample));
            startFj = System.nanoTime();
            sortedLarge = pool.invoke(new MergeSortTask(large));
        }
        long fjTimeMs = (System.nanoTime() - startFj) / 1_000_000L;

        long startSeq = System.nanoTime();
        Arrays.sort(expected);
        long seqTimeMs = (System.nanoTime() - startSeq) / 1_000_000L;

        System.out.println("Przyklad po sortowaniu:    " + Arrays.toString(sortedSample));
        System.out.println("\nTest wydajnosci i poprawnosci dla " + large.length + " elementow:");
        System.out.println("Czas ForkJoin MergeSort:   " + fjTimeMs + " ms");
        System.out.println("Czas Arrays.sort (sekw.):  " + seqTimeMs + " ms");
        System.out.println("Zgodnosc z Arrays.sort:    " + Arrays.equals(sortedLarge, expected));
    }
}
