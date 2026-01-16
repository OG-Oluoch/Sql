import ddl.Query;
import ddl.Rdbms;

import java.time.LocalDate;
import java.util.Map;
import java.util.Scanner;

public class SqlMain {

    private static Rdbms db = new Rdbms();
    private static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        // Initialize database
        System.out.println("=== Simple RDBMS - Task Manager Demo ===\n");

        db.execute("CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR NOT NULL, email VARCHAR UNIQUE)");
        db.execute("CREATE TABLE tasks (id INT PRIMARY KEY, user_id INT NOT NULL, title VARCHAR NOT NULL, completed BOOLEAN, created_date DATE)");

        System.out.println("Database initialized with tables: users, tasks\n");

        // Main menu loop
        while (true) {
            System.out.println("\n=== MAIN MENU ===");
            System.out.println("1. User Management");
            System.out.println("2. Task Management");
            System.out.println("3. SQL REPL");
            System.out.println("4. View All Data");
            System.out.println("5. Exit");
            System.out.print("Choose option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    userManagement();
                    break;
                case "2":
                    taskManagement();
                    break;
                case "3":
                    sqlRepl();
                    break;
                case "4":
                    viewAllData();
                    break;
                case "5":
                    System.out.println("Goodbye!");
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }

    private static void userManagement() {
        while (true) {
            System.out.println("\n=== USER MANAGEMENT ===");
            System.out.println("1. Add User");
            System.out.println("2. List Users");
            System.out.println("3. Delete User");
            System.out.println("4. Back");
            System.out.print("Choose option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    addUser();
                    break;
                case "2":
                    listUsers();
                    break;
                case "3":
                    deleteUser();
                    break;
                case "4":
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }

    private static void addUser() {
        System.out.print("Enter user name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Enter email: ");
        String email = scanner.nextLine().trim();

        Query usersResult = db.execute("SELECT * FROM users");
        int maxId = 0;
        if (usersResult.getRows() != null) {
            for (Map<String, Object> row : usersResult.getRows()) {
                int id = (Integer) row.get("id");
                if (id > maxId) maxId = id;
            }
        }

        String sql = String.format("INSERT INTO users (id, name, email) VALUES (%d, '%s', '%s')",
                maxId + 1, name, email);
        Query result = db.execute(sql);
        System.out.println(result.getMessage());
    }

    private static void listUsers() {
        Query result = db.execute("SELECT * FROM users");
        System.out.println("\n=== USERS ===");
        if (result.getRows() != null && !result.getRows().isEmpty()) {
            for (Map<String, Object> row : result.getRows()) {
                System.out.printf("ID: %s | Name: %s | Email: %s\n",
                        row.get("id"), row.get("name"), row.get("email"));
            }
        } else {
            System.out.println("No users found");
        }
    }

    private static void deleteUser() {
        System.out.print("Enter user ID to delete: ");
        String id = scanner.nextLine().trim();
        Query result = db.execute("DELETE FROM users WHERE id = " + id);
        System.out.println(result.getMessage());
    }

    private static void taskManagement() {
        while (true) {
            System.out.println("\n=== TASK MANAGEMENT ===");
            System.out.println("1. Add Task");
            System.out.println("2. List Tasks");
            System.out.println("3. Toggle Task Completion");
            System.out.println("4. Delete Task");
            System.out.println("5. Back");
            System.out.print("Choose option: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    addTask();
                    break;
                case "2":
                    listTasks();
                    break;
                case "3":
                    toggleTask();
                    break;
                case "4":
                    deleteTask();
                    break;
                case "5":
                    return;
                default:
                    System.out.println("Invalid option");
            }
        }
    }

    private static void addTask() {
        listUsers();
        System.out.print("\nEnter user ID: ");
        String userId = scanner.nextLine().trim();
        System.out.print("Enter task title: ");
        String title = scanner.nextLine().trim();

        Query tasksResult = db.execute("SELECT * FROM tasks");
        int maxId = 0;
        if (tasksResult.getRows() != null) {
            for (Map<String, Object> row : tasksResult.getRows()) {
                int id = (Integer) row.get("id");
                if (id > maxId) maxId = id;
            }
        }

        String date = LocalDate.now().toString();
        String sql = String.format("INSERT INTO tasks (id, user_id, title, completed, created_date) VALUES (%d, %s, '%s', false, '%s')",
                maxId + 1, userId, title, date);
        Query result = db.execute(sql);
        System.out.println(result.getMessage());
    }

    private static void listTasks() {
        Query result = db.execute("SELECT * FROM tasks");
        System.out.println("\n=== TASKS ===");
        if (result.getRows() != null && !result.getRows().isEmpty()) {
            for (Map<String, Object> row : result.getRows()) {
                String status = Boolean.parseBoolean(row.get("completed").toString()) ? "[X]" : "[ ]";
                System.out.printf("%s ID: %s | User: %s | Title: %s | Date: %s\n",
                        status, row.get("id"), row.get("user_id"), row.get("title"), row.get("created_date"));
            }
        } else {
            System.out.println("No tasks found");
        }
    }

    private static void toggleTask() {
        System.out.print("Enter task ID to toggle: ");
        String id = scanner.nextLine().trim();

        Query currentResult = db.execute("SELECT * FROM tasks WHERE id = " + id);
        if (currentResult.getRows() != null && !currentResult.getRows().isEmpty()) {
            Map<String, Object> task = currentResult.getRows().get(0);
            boolean currentStatus = Boolean.parseBoolean(task.get("completed").toString());
            String sql = String.format("UPDATE tasks SET completed = %s WHERE id = %s", !currentStatus, id);
            Query result = db.execute(sql);
            System.out.println(result.getMessage());
        } else {
            System.out.println("Task not found");
        }
    }

    private static void deleteTask() {
        System.out.print("Enter task ID to delete: ");
        String id = scanner.nextLine().trim();
        Query result = db.execute("DELETE FROM tasks WHERE id = " + id);
        System.out.println(result.getMessage());
    }

    private static void sqlRepl() {
        System.out.println("\n=== SQL REPL ===");
        System.out.println("Enter SQL commands (type 'exit' to return to menu)\n");

        while (true) {
            System.out.print("sql> ");
            String sql = scanner.nextLine().trim();

            if (sql.equalsIgnoreCase("exit")) {
                break;
            }

            if (sql.isEmpty()) {
                continue;
            }

            Query result = db.execute(sql);
            System.out.println(result);
        }
    }

    private static void viewAllData() {
        System.out.println("\n=== ALL USERS ===");
        Query users = db.execute("SELECT * FROM users");
        System.out.println(users);

        System.out.println("\n=== ALL TASKS ===");
        Query tasks = db.execute("SELECT * FROM tasks");
        System.out.println(tasks);
    }
}
