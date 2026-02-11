import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class UsernameAvailabilityService {

    // Stores registered usernames -> userId
    private final ConcurrentHashMap<String, Long> usernameToUserId = new ConcurrentHashMap<>();

    // Tracks how many times a username was attempted
    private final ConcurrentHashMap<String, AtomicInteger> attemptFrequency = new ConcurrentHashMap<>();

    private final AtomicReference<String> mostAttempted = new AtomicReference<>("");
    private final AtomicInteger highestAttempts = new AtomicInteger(0);

    // Check availability in O(1)
    public boolean checkAvailability(String username) {
        trackAttempt(username);
        return !usernameToUserId.containsKey(username);
    }

    // Register username
    public boolean registerUsername(String username, long userId) {
        return usernameToUserId.putIfAbsent(username, userId) == null;
    }

    // Suggest alternatives
    public List<String> suggestAlternatives(String username) {
        List<String> suggestions = new ArrayList<>();

        // Append numbers
        for (int i = 1; i <= 5; i++) {
            String suggestion = username + i;
            if (!usernameToUserId.containsKey(suggestion)) {
                suggestions.add(suggestion);
            }
        }

        // Replace underscore with dot
        if (username.contains("_")) {
            String dotVersion = username.replace("_", ".");
            if (!usernameToUserId.containsKey(dotVersion)) {
                suggestions.add(dotVersion);
            }
        }

        return suggestions;
    }

    // Track username attempts
    private void trackAttempt(String username) {
        attemptFrequency.putIfAbsent(username, new AtomicInteger(0));
        int count = attemptFrequency.get(username).incrementAndGet();

        // Update most attempted username
        while (true) {
            int currentMax = highestAttempts.get();
            if (count > currentMax) {
                if (highestAttempts.compareAndSet(currentMax, count)) {
                    mostAttempted.set(username);
                    break;
                }
            } else {
                break;
            }
        }
    }

    // Get most attempted username
    public String getMostAttempted() {
        return mostAttempted.get();
    }

    // For testing
    public static void main(String[] args) {
        UsernameAvailabilityService service = new UsernameAvailabilityService();

        service.registerUsername("john_doe", 1L);

        System.out.println(service.checkAvailability("john_doe"));     // false
        System.out.println(service.checkAvailability("jane_smith"));   // true

        System.out.println(service.suggestAlternatives("john_doe"));

        // Simulate attempts
        for (int i = 0; i < 10000; i++) {
            service.checkAvailability("admin");
        }

        System.out.println("Most attempted: " + service.getMostAttempted());
    }
}
