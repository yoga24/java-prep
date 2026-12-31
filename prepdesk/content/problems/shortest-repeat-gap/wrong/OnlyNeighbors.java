class Solution {
    int shortestGap(int[] customers) {
        for (int i = 1; i < customers.length; i++) if (customers[i] == customers[i - 1]) return 1;
        return -1;
    }
}
