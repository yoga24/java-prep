// depth | [5,3,8,1,4] | 3
class Solution {
    record Tree(int value, Tree left, Tree right) {}
    Tree insert(Tree t, int v) {
        if (t == null) return new Tree(v, null, null);
        return v < t.value()
                ? new Tree(t.value(), insert(t.left(), v), t.right())
                : new Tree(t.value(), t.left(), insert(t.right(), v));
    }
    int height(Tree t) {
        if (t == null) return 0;
        int l = height(t.left());
        int r = height(t.right());
        return 1 + Math.max(l, r);
    }
    int depth(int[] values) {
        Tree root = null;
        for (int v : values) root = insert(root, v);
        return height(root);
    }
}
