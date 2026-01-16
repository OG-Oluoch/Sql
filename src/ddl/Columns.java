package ddl;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class Columns {

    private String name;
    private String type;
    private boolean primaryKey;
    private boolean unique;
    private boolean notNull;

    public Columns(String name, String type, boolean primaryKey, boolean unique, boolean notNull) {
        this.name = name;
        this.type = type;
        this.primaryKey = primaryKey;
        this.unique = unique;
        this.notNull = notNull;
    }

    public String getName() { return name; }
    public String getType() { return type; }
    public boolean isPrimaryKey() { return primaryKey; }
    public boolean isUnique() { return unique; }
    public boolean isNotNull() { return notNull; }

    public Object validate(Object value) throws Exception {
        if (value == null) {
            if (notNull) throw new Exception("Column " + name + " cannot be null");
            return null;
        }

        switch (type.toUpperCase()) {
            case "INT":
                if (value instanceof Integer) return value;
                try {
                    return Integer.parseInt(value.toString());
                } catch (NumberFormatException e) {
                    throw new Exception("Invalid INT value for " + name);
                }
            case "VARCHAR":
                return value.toString();
            case "BOOLEAN":
                if (value instanceof Boolean) return value;
                return Boolean.parseBoolean(value.toString());
            case "DATE":
                if (value instanceof LocalDate) return value;
                try {
                    return LocalDate.parse(value.toString());
                } catch (DateTimeParseException e) {
                    throw new Exception("Invalid DATE value for " + name);
                }
            default:
                return value;
        }
    }
}
