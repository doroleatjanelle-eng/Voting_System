import java.util.List;
import java.util.Map;

public class Json {

    static String write(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof List) {
            String items = "";
            for (Object item : (List<?>) value) {
                items = addComma(items) + write(item);
            }
            return "[" + items + "]";
        }
        if (value instanceof Map) {
            String pairs = "";
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                pairs = addComma(pairs) + quote(entry.getKey().toString()) + ":" + write(entry.getValue());
            }
            return "{" + pairs + "}";
        }
        return quote(value.toString());
    }

    private static String addComma(String text) {
        if (text.isEmpty()) {
            return text;
        }
        return text + ",";
    }

    private static String quote(String text) {
        String safe = text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
        return "\"" + safe + "\"";
    }
}
