import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FlashSaleInventoryManager {

    // Product stock storage
    private final ConcurrentHashMap<String, AtomicInteger> inventory = new ConcurrentHashMap<>();

    // Waiting list per product (FIFO)
    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<Long>> waitingList = new ConcurrentHashMap<>();

    // Add product with stock
    public void addProduct(String productId, int stock) {
        inventory.put(productId, new AtomicInteger(stock));
        waitingList.put(productId, new ConcurrentLinkedQueue<>());
    }

    // O(1) stock check
    public int checkStock(String productId) {
        AtomicInteger stock = inventory.get(productId);
        return stock == null ? 0 : stock.get();
    }

    // O(1) purchase operation (thread-safe)
    public String purchaseItem(String productId, long userId) {

        AtomicInteger stock = inventory.get(productId);

        if (stock == null) {
            return "Product not found";
        }

        while (true) {
            int currentStock = stock.get();

            if (currentStock <= 0) {
                // Add to waiting list (FIFO)
                waitingList.get(productId).add(userId);
                int position = waitingList.get(productId).size();
                return "Out of stock. Added to waiting list. Position #" + position;
            }

            // Atomic decrement
            if (stock.compareAndSet(currentStock, currentStock - 1)) {
                return "Success. Remaining stock: " + (currentStock - 1);
            }
        }
    }

    // For testing under load
    public static void main(String[] args) throws InterruptedException {

        FlashSaleInventoryManager manager = new FlashSaleInventoryManager();
        manager.addProduct("IPHONE15_256GB", 100);

        ExecutorService executor = Executors.newFixedThreadPool(100);

        for (int i = 1; i <= 50000; i++) {
            final long userId = i;
            executor.submit(() -> {
                String result = manager.purchaseItem("IPHONE15_256GB", userId);
                System.out.println("User " + userId + ": " + result);
            });
        }

        executor.shutdown();
        executor.awaitTermination(1, TimeUnit.MINUTES);

        System.out.println("Final Stock: " + manager.checkStock("IPHONE15_256GB"));
    }
}
