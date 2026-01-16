package ddl;

import java.util.*;

public class Rdbms {

    private Map<String, DataSchema> tables;

    public Rdbms() {
        this.tables = new HashMap<>();
    }

    public Query execute(String sql) {
        try {
            sql = sql.trim();
            String upperSQL = sql.toUpperCase();

            if (upperSQL.startsWith("CREATE TABLE")) {
                return parseCreateTable(sql);
            } else if (upperSQL.startsWith("INSERT INTO")) {
                return parseInsert(sql);
            } else if (upperSQL.startsWith("SELECT")) {
                return parseSelect(sql);
            } else if (upperSQL.startsWith("UPDATE")) {
                return parseUpdate(sql);
            } else if (upperSQL.startsWith("DELETE FROM")) {
                return parseDelete(sql);
            }

            throw new Exception("Unsupported SQL command");
        } catch (Exception e) {
            return new Query("ERROR", e.getMessage(), null, 0);
        }
    }

    private Query parseCreateTable(String sql) throws Exception {
        String pattern = "CREATE TABLE (\\w+)\\s*\\((.*)\\)";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher m = p.matcher(sql);

        if (!m.find()) throw new Exception("Invalid CREATE TABLE syntax");

        String tableName = m.group(1);
        String columnDefs = m.group(2);

        DataSchema table = new DataSchema(tableName);

        for (String def : columnDefs.split(",")) {
            def = def.trim();
            String[] parts = def.split("\\s+");
            String colName = parts[0];
            String colType = parts[1];

            boolean primaryKey = def.toUpperCase().contains("PRIMARY KEY");
            boolean unique = def.toUpperCase().contains("UNIQUE");
            boolean notNull = def.toUpperCase().contains("NOT NULL");

            table.addColumns(new Columns(colName, colType, primaryKey, unique, notNull));
        }

        tables.put(tableName, table);
        return new Query("CREATE", "Table " + tableName + " created", null, 0);
    }

    private Query parseInsert(String sql) throws Exception {
        String pattern = "INSERT INTO (\\w+)\\s*\\(([^)]+)\\)\\s*VALUES\\s*\\(([^)]+)\\)";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher m = p.matcher(sql);

        if (!m.find()) throw new Exception("Invalid INSERT syntax");

        String tableName = m.group(1);
        String[] columns = m.group(2).split(",");
        String[] values = m.group(3).split(",");

        DataSchema table = tables.get(tableName);
        if (table == null) throw new Exception("Table " + tableName + " does not exist");

        Map<String, Object> row = new HashMap<>();
        for (int i = 0; i < columns.length; i++) {
            String col = columns[i].trim();
            String val = values[i].trim().replaceAll("^['\"]|['\"]$", "");
            row.put(col, val);
        }

        table.insert(row);
        return new Query("INSERT", "Row inserted", null, 1);
    }

    private Query parseSelect(String sql) throws Exception {
        String pattern = "SELECT\\s+(.*?)\\s+FROM\\s+(\\w+)(?:\\s+WHERE\\s+(.*))?(?:\\s+JOIN\\s+(\\w+)\\s+ON\\s+(.*))?";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher m = p.matcher(sql);

        if (!m.find()) throw new Exception("Invalid SELECT syntax");

        String tableName = m.group(2);
        String whereClause = m.group(3);
        String joinTable = m.group(4);
        String joinCondition = m.group(5);

        DataSchema table = tables.get(tableName);
        if (table == null) throw new Exception("Table " + tableName + " does not exist");

        List<Map<String, Object>> rows = table.select(whereClause != null ? parseWhere(whereClause) : null);

        // Handle JOIN
        if (joinTable != null && joinCondition != null) {
            DataSchema rightTable = tables.get(joinTable);
            if (rightTable == null) throw new Exception("Table " + joinTable + " does not exist");

            String[] joinParts = joinCondition.split("=");
            String[] leftParts = joinParts[0].trim().split("\\.");
            String[] rightParts = joinParts[1].trim().split("\\.");
            String leftCol = leftParts[1];
            String rightCol = rightParts[1];

            List<Map<String, Object>> joined = new ArrayList<>();
            for (Map<String, Object> leftRow : rows) {
                for (Map<String, Object> rightRow : rightTable.select(null)) {
                    if (Objects.equals(leftRow.get(leftCol), rightRow.get(rightCol))) {
                        Map<String, Object> joinedRow = new HashMap<>(leftRow);
                        joinedRow.putAll(rightRow);
                        joined.add(joinedRow);
                    }
                }
            }
            rows = joined;
        }

        return new Query("SELECT", "ddl.Query executed", rows, rows.size());
    }

    private Query parseUpdate(String sql) throws Exception {
        String pattern = "UPDATE\\s+(\\w+)\\s+SET\\s+(.*?)(?:\\s+WHERE\\s+(.*))?$";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher m = p.matcher(sql);

        if (!m.find()) throw new Exception("Invalid UPDATE syntax");

        String tableName = m.group(1);
        String setClause = m.group(2);
        String whereClause = m.group(3);

        DataSchema table = tables.get(tableName);
        if (table == null) throw new Exception("Table " + tableName + " does not exist");

        Map<String, Object> updates = new HashMap<>();
        for (String part : setClause.split(",")) {
            String[] kv = part.split("=");
            String col = kv[0].trim();
            String val = kv[1].trim().replaceAll("^['\"]|['\"]$", "");
            updates.put(col, val);
        }

        int count = table.update(whereClause != null ? parseWhere(whereClause) : null, updates);
        return new Query("UPDATE", count + " row(s) updated", null, count);
    }

    private Query parseDelete(String sql) throws Exception {
        String pattern = "DELETE FROM\\s+(\\w+)(?:\\s+WHERE\\s+(.*))?";
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern, java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher m = p.matcher(sql);

        if (!m.find()) throw new Exception("Invalid DELETE syntax");

        String tableName = m.group(1);
        String whereClause = m.group(2);

        DataSchema table = tables.get(tableName);
        if (table == null) throw new Exception("Table " + tableName + " does not exist");

        int count = table.delete(whereClause != null ? parseWhere(whereClause) : null);
        return new Query("DELETE", count + " row(s) deleted", null, count);
    }

    private Map<String, Object> parseWhere(String clause) {
        Map<String, Object> condition = new HashMap<>();
        String[] parts = clause.split("=");
        if (parts.length == 2) {
            String key = parts[0].trim();
            String val = parts[1].trim().replaceAll("^['\"]|['\"]$", "");
            condition.put(key, val);
        }
        return condition;
    }

    public Map<String, DataSchema> getTables() {
        return tables;
    }
}
