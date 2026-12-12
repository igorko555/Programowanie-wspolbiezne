package zadanie1;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class Zadanie1 {

    static class DirSizeTask extends RecursiveTask<Long> {
        private static final long serialVersionUID = 1L;
        private final File dir;

        DirSizeTask(File dir) {
            this.dir = dir;
        }

        @Override
        protected Long compute() {
            long totalSize = 0;
            List<DirSizeTask> subTasks = new ArrayList<>();
            File[] files = dir.listFiles();

            if (files != null) {
                for (File f : files) {
                    if (f.isDirectory()) {
                        DirSizeTask task = new DirSizeTask(f);
                        task.fork();
                        subTasks.add(task);
                    } else {
                        totalSize += f.length();
                    }
                }
            }

            for (DirSizeTask task : subTasks) {
                totalSize += task.join();
            }
            return totalSize;
        }
    }

    static class MergeSortTask extends RecursiveTask<int[]> {
        private static final long serialVersionUID = 1L;
        private final int[] array;

        MergeSortTask(int[] array) {
            this.array = array;
        }

        @Override
        protected int[] compute() {
            if (array.length <= 1) {
                return array;
            }
            if (array.length == 2) {
                if (array[0] > array[1]) {
                    return new int[] { array[1], array[0] };
                }
                return array;
            }

            int mid = array.length / 2;
            MergeSortTask left = new MergeSortTask(Arrays.copyOfRange(array, 0, mid));
            MergeSortTask right = new MergeSortTask(Arrays.copyOfRange(array, mid, array.length));

            left.fork();
            int[] rightSorted = right.compute();
            int[] leftSorted = left.join();
            return merge(leftSorted, rightSorted);
        }

        private static int[] merge(int[] left, int[] right) {
            int[] result = new int[left.length + right.length];
            int i = 0, j = 0, k = 0;
            while (i < left.length && j < right.length) {
                result[k++] = (left[i] <= right[j]) ? left[i++] : right[j++];
            }
            while (i < left.length) result[k++] = left[i++];
            while (j < right.length) result[k++] = right[j++];
            return result;
        }
    }

    public static void main(String[] args) {
        ForkJoinPool pool = ForkJoinPool.commonPool();

        System.out.println("a) Fork/Join - zliczanie rozmiaru katalogu:");
        File folder = new File(System.getProperty("user.dir"));
        long sizeBytes = pool.invoke(new DirSizeTask(folder));
        System.out.println("Katalog: " + folder.getAbsolutePath());
        System.out.printf("Laczny rozmiar: %d B (%.2f MB)%n", sizeBytes, sizeBytes / (1024.0 * 1024.0));

        System.out.println("\nb) Fork/Join - sortowanie tablicy (podzial dla dlugosci > 2):");
        int[] sample = { 38, 7, 15, 2, 99, 12, 4, 21 };
        System.out.println("Przed: " + Arrays.toString(sample));
        int[] sortedSample = pool.invoke(new MergeSortTask(sample));
        System.out.println("Po:    " + Arrays.toString(sortedSample));

        int[] big = new int[10_000];
        Random rnd = new Random(1);
        for (int i = 0; i < big.length; i++) big[i] = rnd.nextInt(50_000);
        int[] expected = big.clone();
        Arrays.sort(expected);
        int[] sortedBig = pool.invoke(new MergeSortTask(big));
        System.out.println("Test 10000 elementow zgodny z Arrays.sort: " + Arrays.equals(sortedBig, expected));
    }
}
