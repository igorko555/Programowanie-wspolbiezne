package zadanie3b_shop;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

interface SimpleExecutorService extends ExecutorService {
    @Override
    default List<Runnable> shutdownNow() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isShutdown() { throw new UnsupportedOperationException(); }
    @Override
    default boolean isTerminated() { throw new UnsupportedOperationException(); }
    @Override
    default boolean awaitTermination(long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Callable<T> task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> Future<T> submit(Runnable task, T result) { throw new UnsupportedOperationException(); }
    @Override
    default Future<?> submit(Runnable task) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) { throw new UnsupportedOperationException(); }
    @Override
    default <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws ExecutionException { throw new UnsupportedOperationException(); }
    @Override
    default <T> T invokeAny(Collection<? extends Callable<T>> tasks, long timeout, TimeUnit unit) throws TimeoutException { throw new UnsupportedOperationException(); }
}

class SameThreadExecutor implements SimpleExecutorService {
    @Override
    public void execute(Runnable command) {
        command.run();
    }

    @Override
    public void shutdown() {
    }
}

class OtherThreadExecutor implements SimpleExecutorService {
    private final Set<Thread> threads = new HashSet<>();

    @Override
    public synchronized void execute(Runnable command) {
        Thread t = new Thread(command);
        threads.add(t);
        t.start();
    }

    @Override
    public synchronized void shutdown() {
        for (Thread t : threads) {
            if (t.isAlive()) {
                t.interrupt();
            }
        }
    }
}

class ProductItem {
    final String name;
    final int price;
    private int stock;
    private int sold;

    ProductItem(String name, int price, int stock) {
        this.name = name;
        this.price = price;
        this.stock = stock;
    }

    synchronized String buy(int quantity) {
        if (quantity <= 0) {
            return "ERR INVALID_QTY";
        }
        if (stock < quantity) {
            return String.format("ERR OUT_OF_STOCK %s (stan=%d)", name, stock);
        }
        stock -= quantity;
        sold += quantity;
        return String.format("OK BOUGHT %s x%d (koszt=%d, pozostalo=%d)",
                name, quantity, quantity * price, stock);
    }

    synchronized int getStock() {
        return stock;
    }

    synchronized int getSold() {
        return sold;
    }
}

class ShopInventory {
    private final Map<String, ProductItem> catalog = new ConcurrentHashMap<>();

    ShopInventory() {
        catalog.put("Laptop", new ProductItem("Laptop", 3000, 6));
        catalog.put("Monitor", new ProductItem("Monitor", 900, 10));
        catalog.put("Mysz", new ProductItem("Mysz", 100, 15));
    }

    public String handleRequest(String request) {
        String[] parts = request.trim().split("\\s+");
        if (parts.length == 0) {
            return "ERR EMPTY";
        }
        String cmd = parts[0].toUpperCase(Locale.ROOT);
        if ("LIST".equals(cmd)) {
            StringBuilder sb = new StringBuilder("OK LIST");
            for (ProductItem item : catalog.values()) {
                sb.append(" ").append(item.name).append("=").append(item.getStock());
            }
            return sb.toString();
        }
        if ("BUY".equals(cmd) && parts.length == 3) {
            ProductItem item = catalog.get(parts[1]);
            if (item == null) {
                return "ERR UNKNOWN_PRODUCT";
            }
            int qty = Integer.parseInt(parts[2]);
            return item.buy(qty);
        }
        return "ERR UNKNOWN_CMD";
    }

    public int totalRemaining() {
        int sum = 0;
        for (ProductItem item : catalog.values()) {
            sum += item.getStock();
        }
        return sum;
    }

    public int totalSold() {
        int sum = 0;
        for (ProductItem item : catalog.values()) {
            sum += item.getSold();
        }
        return sum;
    }

    public long totalRevenue() {
        long rev = 0L;
        for (ProductItem item : catalog.values()) {
            rev += (long) item.getSold() * item.price;
        }
        return rev;
    }
}

class ShopOrderTask implements Runnable {
    private final Socket socket;
    private final ShopInventory inventory;
    private final CountDownLatch completedLatch;

    ShopOrderTask(Socket socket, ShopInventory inventory, CountDownLatch completedLatch) {
        this.socket = socket;
        this.inventory = inventory;
        this.completedLatch = completedLatch;
    }

    @Override
    public void run() {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
            String req = in.readLine();
            TimeUnit.MILLISECONDS.sleep(100);
            String resp = req != null ? inventory.handleRequest(req) : "ERR EMPTY";
            out.println(resp);
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            completedLatch.countDown();
        }
    }
}

class ShopServer implements Runnable {
    private final ServerSocket serverSocket;
    private final ExecutorService executor;
    private final ShopInventory inventory;
    private final int expectedClients;
    private final CountDownLatch completedLatch;

    ShopServer(ExecutorService executor, ShopInventory inventory, int expectedClients) throws IOException {
        this.serverSocket = new ServerSocket(0);
        this.executor = executor;
        this.inventory = inventory;
        this.expectedClients = expectedClients;
        this.completedLatch = new CountDownLatch(expectedClients);
    }

    int getPort() {
        return serverSocket.getLocalPort();
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < expectedClients; i++) {
                Socket client = serverSocket.accept();
                executor.execute(new ShopOrderTask(client, inventory, completedLatch));
            }
            completedLatch.await();
        } catch (Exception e) {
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
    }
}

public class ShopComparisonDemo {

    private static final int CLIENT_COUNT = 12;
    private static final int INITIAL_TOTAL_STOCK = 31;

    interface ExecutorFactory {
        ExecutorService create();
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Porownanie wariantow serwera sklepu (klient-serwer TCP, " + CLIENT_COUNT + " klientow)\n");

        List<Map.Entry<String, ExecutorFactory>> variants = List.of(
                Map.entry("1. TheSameThread", SameThreadExecutor::new),
                Map.entry("2. OtherThread", OtherThreadExecutor::new),
                Map.entry("3. SingleThreadPool", Executors::newSingleThreadExecutor),
                Map.entry("4. CachedThreadPool", Executors::newCachedThreadPool),
                Map.entry("5. FixedThreadPool(3)", () -> Executors.newFixedThreadPool(3))
        );

        List<String> summaryLines = new ArrayList<>();
        for (Map.Entry<String, ExecutorFactory> entry : variants) {
            summaryLines.add(runVariant(entry.getKey(), entry.getValue().create()));
        }

        System.out.println("=== TABELA POROWNAWCZA SERWERA SKLEPU ===");
        for (String line : summaryLines) {
            System.out.println(line);
        }
    }

    private static String runVariant(String label, ExecutorService serverExecutor) throws Exception {
        ShopInventory inventory = new ShopInventory();
        ShopServer server = new ShopServer(serverExecutor, inventory, CLIENT_COUNT);
        int port = server.getPort();
        Thread serverThread = new Thread(server, "ShopServer-" + label);
        serverThread.start();

        ExecutorService clientPool = Executors.newCachedThreadPool();
        AtomicInteger successfulPurchases = new AtomicInteger(0);
        Instant start = Instant.now();

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final int id = i;
            clientPool.execute(() -> {
                String cmd;
                if (id % 3 == 0) {
                    cmd = "BUY Laptop 2";
                } else if (id % 3 == 1) {
                    cmd = "BUY Monitor 1";
                } else {
                    cmd = "BUY Mysz 2";
                }
                try (Socket socket = new Socket("localhost", port);
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                    out.println(cmd);
                    String resp = in.readLine();
                    if (resp != null && resp.startsWith("OK")) {
                        successfulPurchases.incrementAndGet();
                    }
                    if (id < 4) {
                        System.out.printf("  [%s | Klient-%d] %s => %s%n", label, id + 1, cmd, resp);
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }

        clientPool.shutdown();
        clientPool.awaitTermination(10, TimeUnit.SECONDS);
        serverThread.join();

        long elapsedMs = Duration.between(start, Instant.now()).toMillis();
        int remaining = inventory.totalRemaining();
        int sold = inventory.totalSold();
        boolean invariantOk = (remaining + sold == INITIAL_TOTAL_STOCK);

        return String.format("%-24s | Czas: %4d ms | Zakupy OK: %2d/%d | Sprzedano: %d | Stan: %d | Przychod: %d zl | Invariant=%s",
                label, elapsedMs, successfulPurchases.get(), CLIENT_COUNT, sold, remaining, inventory.totalRevenue(), invariantOk);
    }
}
