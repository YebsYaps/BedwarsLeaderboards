package bedwars;

import java.util.*;

/** Small JSON reader/writer so the server has no dependencies. Objects map to Map, arrays to List. */
final class Json {
    private final String src;
    private int pos;

    private Json(String src) { this.src = src; }

    static Object parse(String text) { return new Json(text).value(); }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(Object o) { return o instanceof Map ? (Map<String, Object>) o : Map.of(); }

    static List<?> list(Object o) { return o instanceof List<?> l ? l : List.of(); }

    static String string(Map<String, Object> m, String key, String fallback) {
        return m.get(key) instanceof String s ? s : fallback;
    }

    static double number(Map<String, Object> m, String key) {
        return m.get(key) instanceof Number n ? n.doubleValue() : 0;
    }

    // ---- reading ----

    private void skipSpace() {
        while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) pos++;
    }

    private Object value() {
        skipSpace();
        char c = src.charAt(pos);
        if (c == '{') return readObject();
        if (c == '[') return readArray();
        if (c == '"') return readString();
        if (src.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
        if (src.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
        if (src.startsWith("null", pos)) { pos += 4; return null; }
        int start = pos;
        while (pos < src.length() && "+-0123456789.eE".indexOf(src.charAt(pos)) >= 0) pos++;
        return Double.parseDouble(src.substring(start, pos));
    }

    private Map<String, Object> readObject() {
        Map<String, Object> out = new LinkedHashMap<>();
        pos++;
        skipSpace();
        if (src.charAt(pos) == '}') { pos++; return out; }
        do {
            skipSpace();
            String key = readString();
            skipSpace();
            pos++; // ':'
            out.put(key, value());
            skipSpace();
        } while (src.charAt(pos++) == ',');
        return out;
    }

    private List<Object> readArray() {
        List<Object> out = new ArrayList<>();
        pos++;
        skipSpace();
        if (src.charAt(pos) == ']') { pos++; return out; }
        do {
            out.add(value());
            skipSpace();
        } while (src.charAt(pos++) == ',');
        return out;
    }

    private String readString() {
        StringBuilder sb = new StringBuilder();
        pos++;
        for (char c; (c = src.charAt(pos++)) != '"'; ) {
            if (c != '\\') { sb.append(c); continue; }
            char esc = src.charAt(pos++);
            switch (esc) {
                case 'n' -> sb.append('\n');
                case 't' -> sb.append('\t');
                case 'r' -> sb.append('\r');
                case 'b' -> sb.append('\b');
                case 'f' -> sb.append('\f');
                case 'u' -> { sb.append((char) Integer.parseInt(src.substring(pos, pos + 4), 16)); pos += 4; }
                default -> sb.append(esc);
            }
        }
        return sb.toString();
    }

    // ---- writing ----

    static String write(Object value) {
        StringBuilder sb = new StringBuilder();
        write(value, sb);
        return sb.toString();
    }

    private static void write(Object value, StringBuilder sb) {
        switch (value) {
            case null -> sb.append("null");
            case String s -> quote(s, sb);
            case Boolean b -> sb.append(b);
            case Number n -> sb.append(n);
            case long[] arr -> {
                sb.append('[');
                for (int i = 0; i < arr.length; i++) sb.append(i > 0 ? "," : "").append(arr[i]);
                sb.append(']');
            }
            case Map<?, ?> m -> {
                sb.append('{');
                boolean first = true;
                for (var e : m.entrySet()) {
                    if (!first) sb.append(',');
                    first = false;
                    quote(String.valueOf(e.getKey()), sb);
                    sb.append(':');
                    write(e.getValue(), sb);
                }
                sb.append('}');
            }
            case Collection<?> c -> {
                sb.append('[');
                boolean first = true;
                for (Object o : c) {
                    if (!first) sb.append(',');
                    first = false;
                    write(o, sb);
                }
                sb.append(']');
            }
            default -> quote(value.toString(), sb);
        }
    }

    private static void quote(String s, StringBuilder sb) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c < 0x20 ? String.format("\\u%04x", (int) c) : String.valueOf(c));
            }
        }
        sb.append('"');
    }
}
