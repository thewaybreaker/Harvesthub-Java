# Harvest Hub

A console marketplace in Java where farmers sell products to customers. MySQL stores the users, products and orders. The program uses JDBC.

## Requirements

- JDK 17 or later
- MySQL Server 8 or later
- A MySQL user that can create a database

## Quick start

1. Get the project:

   ```bash
   git clone https://github.com/thewaybreaker/HarvestHub.git
   cd HarvestHub
   ```

2. Set your MySQL user name and password in both files below. They must match:

   - `src/main/db/DBConnection.java`
   - `src/main/db/DatabaseSetup.java`

   The default MySQL username and password are set to `root` and `root`. Change them according to your MySQL configuration.

3. Start MySQL. Then compile and run.

   Windows:

   ```bash
   javac -cp "lib/mysql-connector-j-26.10.0.jar" -d out $(find src/main -name "*.java")
   java -cp "out;lib/mysql-connector-j-26.10.0.jar" Main
   ```

   Linux or macOS:

   ```bash
   mkdir -p out
   javac -cp "lib/mysql-connector-j-26.10.0.jar" -d out $(find src/main -name "*.java")
   java -cp "out:lib/mysql-connector-j-26.10.0.jar" Main
   ```

   If `find` does not work in your shell:

   ```bash
   javac -cp "lib/mysql-connector-j-26.10.0.jar" -d out src/main/Main.java src/main/db/*.java src/main/model/*.java src/main/service/*.java
   ```

4. Pick an option in the start menu. On the first start, the program creates the `harvesthub` database and its tables.

Read `PROJECT_GUIDE.md` for the features, database tables, file-by-file guide, design notes and test cases.
