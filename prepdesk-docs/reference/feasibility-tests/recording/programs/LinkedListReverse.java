// reverse | [1,2,3,4] | [4, 3, 2, 1]
class Solution {
    static class Node {
        int value;
        Node next;
        Node(int value) {
            this.value = value;
        }
    }
    int[] reverse(int[] values) {
        Node head = null, tail = null;
        for (int v : values) {
            Node n = new Node(v);
            if (head == null) head = n;
            else tail.next = n;
            tail = n;
        }
        Node previous = null;
        while (head != null) {
            Node next = head.next;
            head.next = previous;
            previous = head;
            head = next;
        }
        int[] out = new int[values.length];
        int i = 0;
        for (Node n = previous; n != null; n = n.next)
            out[i++] = n.value;
        return out;
    }
}
