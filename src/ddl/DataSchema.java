package ddl;

import java.util.*;
import java.util.stream.Collectors;

public class DataSchema {

    private String name;
    private List<Columns> columns;
    private List<Map<String, Object>> rows;
    private int nextId;
    private Map<String, Index> indexes;
    private String primaryKey;
    private List<List<String>> uniqueConstraints;

    public DataSchema(String name) {
        this.name = name;
        this.columns = new ArrayList<>();
        this.rows = new ArrayList<>();
        this.nextId = 1;
        this.indexes = new HashMap<>();
        this.uniqueConstraints = new ArrayList<>();
    }

    public void addColumns(Columns column) {
        columns.add(column);
        if (column.isPrimaryKey()) {
            primaryKey = column.getName();
            createIndex(Arrays.asList(column.getName()));
        }
        if (column.isUnique()) {
            uniqueConstraints.add(Arrays.asList(column.getName()));
            createIndex(Arrays.asList(column.getName()));
        }
    }

    public void createIndex(List<String> columnNames) {
        String key = String.join(",", columnNames);
        if (!indexes.containsKey(key)) {
            Index index = new Index(columnNames);
            for (Map<String, Object> row : rows) {
                index.add(row, (Integer) row.get("_id"));
            }
            indexes.put(key, index);
        }
    }

    private Map<String, Object> validateRow(Map<String, Object> row, boolean isUpdate, Integer currentId) throws Exception {
        Map<String, Object> validated = new HashMap<>();
        validated.put("_id", currentId != null ? currentId : nextId);

        for (Columns col : columns) {
            validated.put(col.getName(), col.validate(row.get(col.getName())));
        }

        // Check unique constraints
        for (List<String> constraintCols : uniqueConstraints) {
            String key = String.join(",", constraintCols);
            Index index = indexes.get(key);
            if (index != null) {
                List<Object> values = constraintCols.stream()
                        .map(validated::get)
                        .collect(Collectors.toList());
                List<Integer> existing = index.find(values);
                if (!existing.isEmpty() && (!isUpdate || !existing.contains(currentId))) {
                    throw new Exception("UNIQUE constraint violation on columns: " + String.join(", ", constraintCols));
                }
            }
        }

        return validated;
    }

    public Map<String, Object> insert(Map<String, Object> row) throws Exception {
        Map<String, Object> validated = validateRow(row, false, null);
        rows.add(validated);

        for (Index index : indexes.values()) {
            index.add(validated, (Integer) validated.get("_id"));
        }

        nextId++;
        return validated;
    }

    public int update(Map<String, Object> condition, Map<String, Object> updates) throws Exception {
        List<Map<String, Object>> toUpdate = select(condition);
        int count = 0;

        for (Map<String, Object> row : toUpdate) {
            int rowId = (Integer) row.get("_id");

            // Remove from indexes
            for (Index index : indexes.values()) {
                index.remove(row, rowId);
            }

            // Apply updates
            Map<String, Object> newRow = new HashMap<>(row);
            newRow.putAll(updates);
            Map<String, Object> validated = validateRow(newRow, true, rowId);

            // Update row in place
            row.clear();
            row.putAll(validated);

            // Re-add to indexes
            for (Index index : indexes.values()) {
                index.add(row, rowId);
            }

            count++;
        }

        return count;
    }

    public int delete(Map<String, Object> condition) {
        List<Map<String, Object>> toDelete = select(condition);

        for (Map<String, Object> row : toDelete) {
            int rowId = (Integer) row.get("_id");
            for (Index index : indexes.values()) {
                index.remove(row, rowId);
            }
            rows.remove(row);
        }

        return toDelete.size();
    }

    public List<Map<String, Object>> select(Map<String, Object> condition) {
        if (condition == null) return new ArrayList<>(rows);

        return rows.stream()
                .filter(row -> {
                    for (Map.Entry<String, Object> entry : condition.entrySet()) {
                        Object rowVal = row.get(entry.getKey());
                        Object condVal = entry.getValue();
                        if (!Objects.equals(rowVal, condVal)) return false;
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }

    public String getName() { return name; }
    public List<Columns> getColumns() { return columns; }
}
