// longest | "abcabcbb" | 3
import java.util.*;
class Solution {
    int longest(String s) {
        Set<Character> window = new HashSet<>();
        int left = 0, best = 0;
        for (int right = 0; right < s.length(); right++) {
            while (!window.add(s.charAt(right))) {
                window.remove(s.charAt(left++));
            }
            best = Math.max(best, right - left + 1);
        }
        return best;
    }
}
