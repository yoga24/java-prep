// shortestGap | [7,3,5,3,7,7] | 1
import java.util.HashMap;
import java.util.Map;

class Solution {
    int shortestGap(int[] customers) {
        Map<Integer, Integer> lastSeen = new HashMap<>();
        int best = Integer.MAX_VALUE;
        for (int i = 0; i < customers.length; i++) {
            Integer previous = lastSeen.put(customers[i], i);
            if (previous != null) {
                best = Math.min(best, i - previous);
            }
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }
}
