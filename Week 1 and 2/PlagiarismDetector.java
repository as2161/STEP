import java.util.*;

public class PlagiarismDetector {

    private final Map<String, Set<String>> nGramIndex = new HashMap<>();
    private final Map<String, Integer> documentSizes = new HashMap<>();
    private final int N; // n-gram size

    public PlagiarismDetector(int n) {
        this.N = n;
    }

    // Add document to system
    public void addDocument(String documentId, String content) {
        List<String> nGrams = generateNGrams(content);
        documentSizes.put(documentId, nGrams.size());

        for (String nGram : nGrams) {
            nGramIndex
                    .computeIfAbsent(nGram, k -> new HashSet<>())
                    .add(documentId);
        }
    }

    // Analyze a new document
    public void analyzeDocument(String documentId, String content) {
        List<String> nGrams = generateNGrams(content);
        Map<String, Integer> matchCounts = new HashMap<>();

        for (String nGram : nGrams) {
            Set<String> docs = nGramIndex.get(nGram);
            if (docs != null) {
                for (String doc : docs) {
                    matchCounts.put(doc, matchCounts.getOrDefault(doc, 0) + 1);
                }
            }
        }

        System.out.println("Extracted " + nGrams.size() + " n-grams");

        for (Map.Entry<String, Integer> entry : matchCounts.entrySet()) {
            String comparedDoc = entry.getKey();
            int matches = entry.getValue();

            int totalNGrams = nGrams.size();
            double similarity = (matches * 100.0) / totalNGrams;

            System.out.println("Found " + matches + " matching n-grams with \""
                    + comparedDoc + "\"");
            System.out.printf("Similarity: %.2f%%\n", similarity);

            if (similarity > 60) {
                System.out.println("⚠ PLAGIARISM DETECTED");
            }
        }
    }

    // Generate n-grams
    private List<String> generateNGrams(String content) {
        List<String> words = tokenize(content);
        List<String> nGrams = new ArrayList<>();

        for (int i = 0; i <= words.size() - N; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < N; j++) {
                sb.append(words.get(i + j)).append(" ");
            }
            nGrams.add(sb.toString().trim());
        }

        return nGrams;
    }

    // Simple tokenizer
    private List<String> tokenize(String content) {
        return Arrays.asList(content
                .toLowerCase()
                .replaceAll("[^a-z0-9 ]", "")
                .split("\\s+"));
    }

    // Test
    public static void main(String[] args) {
        PlagiarismDetector detector = new PlagiarismDetector(5);

        detector.addDocument("essay_089.txt",
                "Artificial intelligence is transforming the world of technology and innovation");

        detector.addDocument("essay_092.txt",
                "Artificial intelligence is transforming the world of technology and innovation rapidly in modern times");

        detector.analyzeDocument("essay_123.txt",
                "Artificial intelligence is transforming the world of technology and innovation in education");
    }
}
