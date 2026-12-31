// cost | [4,3,2,6] | 29
import java.util.*;
class Solution {
    int cost(int[] ropes) {
        PriorityQueue<Integer> heap = new PriorityQueue<>();
        for (int r : ropes) heap.add(r);
        int total = 0;
        while (heap.size() > 1) {
            int joined = heap.remove() + heap.remove();
            total += joined;
            heap.add(joined);
        }
        return total;
    }
}
