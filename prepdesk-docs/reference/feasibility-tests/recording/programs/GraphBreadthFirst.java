// distance | 5 ; [0,1,1,2,0,3,3,4] | 2
import java.util.*;
class Solution {
    int distance(int nodes, int[] edges) {
        Map<Integer, List<Integer>> next = new TreeMap<>();
        for (int i = 0; i < nodes; i++) next.put(i, new ArrayList<>());
        for (int i = 0; i < edges.length; i += 2) {
            next.get(edges[i]).add(edges[i + 1]);
            next.get(edges[i + 1]).add(edges[i]);
        }
        int[] seen = new int[nodes];
        Arrays.fill(seen, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(0);
        seen[0] = 0;
        while (!queue.isEmpty()) {
            int node = queue.remove();
            for (int other : next.get(node)) {
                if (seen[other] < 0) {
                    seen[other] = seen[node] + 1;
                    queue.add(other);
                }
            }
        }
        return seen[nodes - 1];
    }
}
