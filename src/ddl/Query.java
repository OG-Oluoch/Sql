package ddl;

import java.util.List;
import java.util.Map;

public class Query {

    private String type;
    private String message;
    private List<Map<String, Object>> rows;
    private int rowCount;

    public Query(String type, String message, List<Map<String, Object>> rows, int rowCount) {
        this.type = type;
        this.message = message;
        this.rows = rows;
        this.rowCount = rowCount;
    }

    public String getType() { return type; }
    public String getMessage() { return message; }
    public List<Map<String, Object>> getRows() { return rows; }
    public int getRowCount() { return rowCount; }

    @Override
    public String toString() {
        if (type.equals("ERROR")) return "Error: " + message;
        if (rows != null && !rows.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append(type).append(" - ").append(rowCount).append(" row(s)\n");
            for (Map<String, Object> row : rows) {
                sb.append(row).append("\n");
            }
            return sb.toString();
        }
        return type + " - " + message;
    }
}
