package ddl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Index {

    private List<String> columns;
    private Map<String, List<Integer>> map;

    public Index(List<String> columns) {
        this.columns = columns;
        this.map = new HashMap<>();
    }

    private String buildKey(Map<String, Object> row) {
        return columns.stream()
                .map(col -> String.valueOf(row.get(col)))
                .collect(Collectors.joining("|"));
    }

    public void add(Map<String, Object> row, int rowId) {
        String key = buildKey(row);
        map.computeIfAbsent(key, k -> new ArrayList<>()).add(rowId);
    }

    public void remove(Map<String, Object> row, int rowId) {
        String key = buildKey(row);
        List<Integer> ids = map.get(key);
        if (ids != null) {
            ids.remove(Integer.valueOf(rowId));
            if (ids.isEmpty()) map.remove(key);
        }
    }

    public List<Integer> find(List<Object> values) {
        String key = values.stream()
                .map(String::valueOf)
                .collect(Collectors.joining("|"));
        return map.getOrDefault(key, new ArrayList<>());
    }
}
