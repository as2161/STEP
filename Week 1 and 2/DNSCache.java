import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DNSCache {

    // DNS Entry class
    static class DNSEntry {
        String domain;
        String ipAddress;
        long expiryTime;

        DNSEntry(String domain, String ipAddress, long ttlSeconds) {
            this.domain = domain;
            this.ipAddress = ipAddress;
            this.expiryTime = System.currentTimeMillis() + ttlSeconds * 1000;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    private final int maxSize;

    // LRU cache (accessOrder=true enables LRU)
    private final Map<String, DNSEntry> cache;

    // Metrics
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong totalLookupTime = new AtomicLong();

    public DNSCache(int maxSize) {
        this.maxSize = maxSize;

        this.cache = Collections.synchronizedMap(
                new LinkedHashMap<String, DNSEntry>(16, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                        return size() > DNSCache.this.maxSize;
                    }
                });

        startCleanupTask();
    }

    // Resolve domain
    public String resolve(String domain) {
        long startTime = System.nanoTime();

        DNSEntry entry = cache.get(domain);

        if (entry != null && !entry.isExpired()) {
            hits.incrementAndGet();
            recordTime(startTime);
            return entry.ipAddress;
        }

        // Expired or not found
        if (entry != null) {
            cache.remove(domain);
        }

        misses.incrementAndGet();

        // Simulate upstream DNS query
        String ip = queryUpstreamDNS(domain);

        // Store with TTL (example: 5 minutes)
        cache.put(domain, new DNSEntry(domain, ip, 300));

        recordTime(startTime);
        return ip;
    }

    // Simulated upstream DNS lookup
    private String queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100); // simulate 100ms network delay
        } catch (InterruptedException ignored) {}
        return "172.217.14." + new Random().nextInt(255);
    }

    // Background cleanup thread
    private void startCleanupTask() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            synchronized (cache) {
                Iterator<Map.Entry<String, DNSEntry>> it = cache.entrySet().iterator();
                while (it.hasNext()) {
                    if (it.next().getValue().isExpired()) {
                        it.remove();
                    }
                }
            }
        }, 1, 1, TimeUnit.MINUTES);
    }

    private void recordTime(long startTime) {
        long duration = System.nanoTime() - startTime;
        totalLookupTime.addAndGet(duration);
    }

    public String getCacheStats() {
        long hitCount = hits.get();
        long missCount = misses.get();
        long total = hitCount + missCount;

        double hitRate = total == 0 ? 0 : (hitCount * 100.0) / total;
        double avgLookupMs = total == 0 ? 0 :
                (totalLookupTime.get() / 1_000_000.0) / total;

        return String.format("Hit Rate: %.2f%%, Avg Lookup Time: %.2f ms",
                hitRate, avgLookupMs);
    }

    // Testing
    public static void main(String[] args) throws InterruptedException {
        DNSCache dnsCache = new DNSCache(3);

        System.out.println("Resolving google.com: " + dnsCache.resolve("google.com"));
        System.out.println("Resolving google.com: " + dnsCache.resolve("google.com"));

        Thread.sleep(2000);

        System.out.println("Resolving openai.com: " + dnsCache.resolve("openai.com"));
        System.out.println("Resolving github.com: " + dnsCache.resolve("github.com"));

        System.out.println(dnsCache.getCacheStats());
    }
}
