// subsets | [1,2,3] | "[[], [1], [1, 2], [1, 2, 3], [1, 3], [2], [2, 3], [3]]"
import java.util.*;
class Solution {
    private final List<List<Integer>> all = new ArrayList<>();
    String subsets(int[] values) {
        choose(values, 0, new ArrayList<>());
        return all.toString();
    }
    private void choose(int[] values, int from, List<Integer> chosen) {
        all.add(List.copyOf(chosen));
        for (int i = from; i < values.length; i++) {
            chosen.add(values[i]);
            choose(values, i + 1, chosen);
            chosen.removeLast();
        }
    }
}
