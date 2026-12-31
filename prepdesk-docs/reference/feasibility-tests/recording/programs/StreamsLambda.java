// top | [5,12,7,20,3] | "20,12,7"
import java.util.*;
import java.util.stream.*;
class Solution {
    String top(int[] values) {
        int limit = 3;
        return Arrays.stream(values)
                .boxed()
                .filter(v -> {
                    boolean keep = v > 4;
                    return keep;
                })
                .sorted(Comparator.reverseOrder())
                .limit(limit)
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }
}
