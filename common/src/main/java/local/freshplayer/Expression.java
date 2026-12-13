package local.freshplayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Compiles CEM expressions once. Logical operators and if() short circuit. */
public final class Expression {
    @FunctionalInterface public interface Node { double get(double[] values); }
    private final String text;
    private final ToIntFunction<String> symbols;
    private int pos;

    private Expression(String text, ToIntFunction<String> symbols) {
        this.text = text; this.symbols = symbols;
    }

    public static Node compile(String text, ToIntFunction<String> symbols) {
        Expression p = new Expression(text, symbols);
        Node result = p.binary(0);
        p.space();
        if (p.pos != text.length()) throw p.error("Unexpected input");
        return result;
    }

    private static final String[][] OPS = {{"||"}, {"&&"}, {"==", "!="}, {"<=", ">=", "<", ">"}, {"+", "-"}, {"*", "/", "%"}};
    private Node binary(int level) {
        if (level == OPS.length) return unary();
        Node left = binary(level + 1);
        while (true) {
            String found = null;
            for (String op : OPS[level]) if (take(op)) { found = op; break; }
            if (found == null) return left;
            Node a = left, b = binary(level + 1);
            left = switch (found) {
                case "+" -> v -> a.get(v) + b.get(v);
                case "-" -> v -> a.get(v) - b.get(v);
                case "*" -> v -> a.get(v) * b.get(v);
                case "/" -> v -> a.get(v) / b.get(v);
                case "%" -> v -> a.get(v) % b.get(v);
                case "<" -> v -> bool(a.get(v) < b.get(v));
                case ">" -> v -> bool(a.get(v) > b.get(v));
                case "<=" -> v -> bool(a.get(v) <= b.get(v));
                case ">=" -> v -> bool(a.get(v) >= b.get(v));
                case "==" -> v -> bool(equal(a.get(v), b.get(v)));
                case "!=" -> v -> bool(!equal(a.get(v), b.get(v)));
                case "&&" -> v -> bool(a.get(v) != 0 && b.get(v) != 0);
                case "||" -> v -> bool(a.get(v) != 0 || b.get(v) != 0);
                default -> throw error("Operator");
            };
        }
    }

    private Node unary() {
        if (take("!")) { Node n = unary(); return v -> bool(n.get(v) == 0); }
        if (take("-")) { Node n = unary(); return v -> -n.get(v); }
        if (take("+")) return unary();
        if (take("(")) { Node n = binary(0); expect(")"); return n; }
        space();
        int start = pos;
        if (pos < text.length() && (Character.isDigit(text.charAt(pos)) || text.charAt(pos) == '.')) {
            while (pos < text.length() && (Character.isDigit(text.charAt(pos)) || text.charAt(pos) == '.')) pos++;
            double number = Double.parseDouble(text.substring(start, pos));
            return v -> number;
        }
        while (pos < text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || "_.:".indexOf(text.charAt(pos)) >= 0)) pos++;
        if (start == pos) throw error("Expected expression");
        String name = text.substring(start, pos);
        if (take("(")) {
            if (name.equals("nbt")) {
                int rawStart = pos;
                while (pos < text.length() && text.charAt(pos) != ')') pos++;
                String raw = text.substring(rawStart, pos).replaceAll("\\s+", "");
                expect(")");
                int index = symbols.applyAsInt("nbt:" + raw);
                return v -> v[index];
            }
            List<Node> args = new ArrayList<>();
            if (!take(")")) { do { args.add(binary(0)); } while (take(",")); expect(")"); }
            return function(name, args.toArray(Node[]::new));
        }
        if (name.equals("pi")) return v -> Math.PI;
        if (name.equals("true")) return v -> 1;
        if (name.equals("false")) return v -> 0;
        int index = symbols.applyAsInt(name);
        return v -> v[index];
    }

    private Node function(String name, Node[] a) {
        int n = a.length;
        if (name.equals("if")) {
            if (n < 3 || n % 2 != 1) throw error("if needs condition/value pairs and a default");
            return v -> { for (int i = 0; i < n - 1; i += 2) if (a[i].get(v) != 0) return a[i+1].get(v); return a[n-1].get(v); };
        }
        if (name.equals("in")) {
            if (n < 2) throw error("in needs values");
            return v -> { double x = a[0].get(v); for (int i=1;i<n;i++) if (x == a[i].get(v)) return 1; return 0; };
        }
        int expected = switch (name) { case "clamp", "between" -> 3; case "pow", "min", "max" -> 2; default -> 1; };
        if (n != expected) throw error("Wrong argument count for " + name);
        return switch (name) {
            case "sin" -> v -> Math.sin(a[0].get(v));
            case "cos" -> v -> Math.cos(a[0].get(v));
            case "abs" -> v -> Math.abs(a[0].get(v));
            case "sqrt" -> v -> Math.sqrt(Math.max(0, a[0].get(v)));
            case "exp" -> v -> Math.exp(a[0].get(v));
            case "round" -> v -> Math.round(a[0].get(v));
            case "torad" -> v -> Math.toRadians(a[0].get(v));
            case "todeg" -> v -> Math.toDegrees(a[0].get(v));
            case "wraprad" -> v -> wrap(a[0].get(v));
            case "pow" -> v -> Math.pow(a[0].get(v), a[1].get(v));
            case "min" -> v -> Math.min(a[0].get(v), a[1].get(v));
            case "max" -> v -> Math.max(a[0].get(v), a[1].get(v));
            case "clamp" -> v -> Math.max(a[1].get(v), Math.min(a[2].get(v), a[0].get(v)));
            case "between" -> v -> bool(a[0].get(v) >= a[1].get(v) && a[0].get(v) <= a[2].get(v));
            case "random" -> v -> { long bits = Double.doubleToLongBits(a[0].get(v)); bits = (bits ^ (bits >>> 33)) * 0xff51afd7ed558ccdL; return (bits >>> 11) * 0x1.0p-53; };
            default -> throw error("Unknown function " + name);
        };
    }

    public static double wrap(double value) { return value - Math.floor((value + Math.PI) / (Math.PI * 2)) * Math.PI * 2; }
    // CEM inputs originate as floats; e.g. the vanilla crouch Y is 3.200000047.
    private static boolean equal(double a, double b) { return Math.abs(a-b) <= 1e-6; }
    private static double bool(boolean b) { return b ? 1 : 0; }
    private void space() { while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++; }
    private boolean take(String token) { space(); if (!text.startsWith(token,pos)) return false; pos += token.length(); return true; }
    private void expect(String token) { if (!take(token)) throw error("Expected " + token); }
    private IllegalArgumentException error(String message) { return new IllegalArgumentException(message + " at " + pos + " in " + text); }
}
