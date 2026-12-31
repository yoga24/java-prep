// sum | "4,x,6" | 10
class Solution {
    int bad;
    int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            bad++;
            return 0;
        } finally {
            bad += 0;
        }
    }
    int sum(String text) {
        int total = 0;
        for (String part : text.split(",")) {
            total += parse(part);
        }
        return total;
    }
}
