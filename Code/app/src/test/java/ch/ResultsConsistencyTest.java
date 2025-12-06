package ch;

import org.junit.Test;
import static org.junit.Assert.*;

import java.io.*;
import java.util.*;

public class ResultsConsistencyTest {

    /**
     * Reads the results CSV file safely (like CSVReaderSimple).
     */
    private List<Integer> loadDistances() {
        
        String filePath = "C:\\Users\\juand\\OneDrive\\Documents\\Software Design ITU Classes\\Third Semester Classes\\Applied Algorithms\\Hand-Ins\\Homework 3\\contraction-hierarchies\\Code\\results_ch.csv";
        List<Integer> distances = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line = br.readLine(); // Skip header
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length > 5) {
                    try {
                        distances.add(Integer.parseInt(parts[5].trim()));
                    } catch (NumberFormatException e) {
                        // Ignore bad lines
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading CSV: " + e.getMessage());
            // Don’t throw fail here, just return an empty list
            return distances;
        }

        return distances;
    }

    /**
     * Test 1: Checks Bidirectional Dijkstra vs Normal Dijkstra.
     */
    @Test
    public void testBidirectionalMatchesDijkstra() {
        List<Integer> distances = loadDistances();
        assertFalse("No data loaded from CSV.", distances.isEmpty());

        int mismatchCount = 0;
        for (int i = 0; i + 1 < distances.size(); i += 3) {
            int dijkstraDist = distances.get(i);
            int bidijkstraDist = distances.get(i + 1);
            if (dijkstraDist != bidijkstraDist) {
                mismatchCount++;
                System.err.printf("Mismatch #%d → Dijkstra=%d, BiDijkstra=%d%n",
                        i / 3, dijkstraDist, bidijkstraDist);
            }
        }

        System.out.println("Bidirectional vs Dijkstra mismatches: " + mismatchCount);
        assertTrue("Bidirectional Dijkstra should match Dijkstra", mismatchCount == 0);
    }

    /**
     * Test 2: Checks CH Bidirectional Dijkstra vs Bidirectional Dijkstra.
     */
    @Test
    public void testCHBidirectionalMatchesBidirectional() {
        List<Integer> distances = loadDistances();
        assertFalse("No data loaded from CSV.", distances.isEmpty());

        int mismatchCount = 0;
        for (int i = 0; i + 2 < distances.size(); i += 3) {
            int bidijkstraDist = distances.get(i + 1);
            int chbidijkstraDist = distances.get(i + 2);
            if (bidijkstraDist != chbidijkstraDist) {
                mismatchCount++;
                System.err.printf("Mismatch #%d → BiDijkstra=%d, CHBiDijkstra=%d%n",
                        i / 3, bidijkstraDist, chbidijkstraDist);
            }
        }

        System.out.println("CH Bidirectional vs Bidirectional mismatches: " + mismatchCount);
        assertTrue("CH Bidirectional Dijkstra should match Bidirectional Dijkstra", mismatchCount == 0);
    }
}


