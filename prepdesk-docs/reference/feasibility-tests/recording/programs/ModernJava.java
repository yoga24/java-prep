// area | "c2,r3x4" | "12,12"
import java.util.*;
class Solution {
    sealed interface Shape permits Circle, Box {}
    record Circle(long radius) implements Shape {}
    record Box(long width, double height) implements Shape {}
    enum Size { SMALL, LARGE }
    static String area(String text) {
        var out = new StringJoiner(",");
        for (String s : text.split(",")) {
            char kind = s.charAt(0);
            Shape shape = switch (kind) {
                case 'c' -> new Circle(Long.parseLong(s.substring(1)));
                default -> {
                    String[] p = s.substring(1).split("x");
                    yield new Box(Long.parseLong(p[0]), Double.parseDouble(p[1]));
                }
            };
            double area = switch (shape) {
                case Circle(long r) -> 3 * r * r;
                case Box b when b.width() > 100 -> -1;
                case Box(long w, double h) -> w * h;
            };
            Size size = area > 10 ? Size.LARGE : Size.SMALL;
            if (size == Size.LARGE) out.add(String.valueOf((int) area));
        }
        return out.toString();
    }
}
