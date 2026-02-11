import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.LongAdder;

public class RealTimeAnalytics {

    // Page → total views
    private final ConcurrentHashMap<String, LongAdder> pageViews = new ConcurrentHashMap<>();

    // Page → unique users
    private final ConcurrentHashMap<String, Set<String>> uniqueVisitors = new ConcurrentHashMap<>();

    // Source → total visits
    private final ConcurrentHashMap<String, LongAdder> trafficSources = new ConcurrentHashMap<>();

    // Process incoming event
    public void processEvent(String url, String userId, String source) {

        // Increment page view
        pageViews.computeIfAbsent(url, k -> new LongAdder()).increment();

        // Track unique visitors
        uniqueVisitors
                .computeIfAbsent(url, k -> ConcurrentHashMap.newKeySet())
                .add(userId);

        // Track traffic source
        trafficSources
                .computeIfAbsent(source, k -> new LongAdder())
                .increment();
    }

    // Get dashboard snapshot
    public void getDashboard() {

        System.out.println("===== DASHBOARD =====");

        // Top 10 pages
        PriorityQueue<Map.Entry<String, LongAdder>> pq =
                new PriorityQueue<>(Comparator.comparingLong(e -> e.getValue().sum()));

        for (Map.Entry<String, LongAdder> entry : pageViews.entrySet()) {
            pq.offer(entry);
            if (pq.size() > 10) {
                pq.poll();
            }
        }

        List<Map.Entry<String, LongAdder>> topPages = new ArrayList<>();
        while (!pq.isEmpty()) {
            topPages.add(pq.poll());
        }
        Collections.reverse(topPages);

        System.out.println("Top Pages:");
        for (Map.Entry<String, LongAdder> entry : topPages) {
            String page = entry.getKey();
            long views = entry.getValue().sum();
            int unique = uniqueVisitors.getOrDefault(page, Collections.emptySet()).size();

            System.out.println(page + " - " + views + " views (" + unique + " unique)");
        }

        // Traffic source distribution
        long totalTraffic = trafficSources.values()
                .stream()
                .mapToLong(LongAdder::sum)
                .sum();

        System.out.println("\nTraffic Sources:");
        for (Map.Entry<String, LongAdder> entry : trafficSources.entrySet()) {
            long count = entry.getValue().sum();
            double percent = (count * 100.0) / totalTraffic;

            System.out.printf("%s: %.2f%%\n", entry.getKey(), percent);
        }

        System.out.println("=====================\n");
    }

    // Auto-refresh dashboard every 5 seconds
    public void startDashboardUpdater() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(this::getDashboard, 5, 5, TimeUnit.SECONDS);
    }

    // Testing simulation
    public static void main(String[] args) {

        RealTimeAnalytics analytics = new RealTimeAnalytics();
        analytics.startDashboardUpdater();

        String[] sources = {"google", "facebook", "direct", "twitter"};
        String[] pages = {"/article/breaking-news", "/sports/championship", "/tech/ai"};

        Random random = new Random();

        // Simulate incoming traffic
        ExecutorService executor = Executors.newFixedThreadPool(10);

        for (int i = 0; i < 100000; i++) {
            executor.submit(() -> {
                String page = pages[random.nextInt(pages.length)];
                String source = sources[random.nextInt(sources.length)];
                String user = "user_" + random.nextInt(50000);

                analytics.processEvent(page, user, source);
            });
        }

        executor.shutdown();
    }
}
