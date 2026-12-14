# Harvest Hub - Project Guide

## 1. Project summary
Harvest Hub is a Java 17 console application that connects farmers directly with
customers. Farmers can manage product listings and customers can browse products,
maintain a cart and place orders. MySQL stores users, products and orders.
`README.md` holds the short start steps. This guide holds the full details.

## 2. Requirements
- JDK 17 or later
- MySQL Server 8 or later
- MySQL user with permission to create a database
- IntelliJ IDEA, Eclipse or VS Code (optional)
- Plain `javac` and `java`. No Maven or Gradle file is needed.

## 3. Features

### Farmer
- Add a product with name, category, price and stock
- View own products
- Search own products by name or category
- Update or delete own products
- View the orders received

### Customer
- View all products
- Search products by name or category
- Sort products by price
- Add products to the cart and change quantities
- View the cart with a total
- Remove items from the cart
- Place an order
- View order history

### Other
- Separate login for customers and farmers. Login checks the role, so a farmer
  cannot enter through customer login.
- Checkout runs on a separate thread with `Runnable`, `Thread` and `join`.
- Each order is one database transaction. Stock goes down only when enough
  stock is left. If one item fails, the whole order rolls back.

## 4. Database setup
Start MySQL first. Then open `src/main/db/DBConnection.java` and
`src/main/db/DatabaseSetup.java`, and set the same user name and password in
both files. The default is user `root` and password `123456`.

The program creates the database and the tables on start, through
`DatabaseSetup.initializeDatabase()`. To make them by hand, run this in
MySQL Workbench:

```sql
CREATE DATABASE IF NOT EXISTS harvesthub;
USE harvesthub;

CREATE TABLE IF NOT EXISTS users (
    user_id INT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    role ENUM('CUSTOMER', 'FARMER') NOT NULL
);

CREATE TABLE IF NOT EXISTS products (
    product_id INT PRIMARY KEY AUTO_INCREMENT,
    farmer_id INT NOT NULL,
    product_name VARCHAR(100) NOT NULL,
    category VARCHAR(60),
    price DECIMAL(10,2) NOT NULL,
    stock INT NOT NULL,
    FOREIGN KEY (farmer_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS orders (
    order_id INT PRIMARY KEY AUTO_INCREMENT,
    customer_id INT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    status VARCHAR(30) DEFAULT 'PLACED',
    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS order_items (
    item_id INT PRIMARY KEY AUTO_INCREMENT,
    order_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(order_id),
    FOREIGN KEY (product_id) REFERENCES products(product_id)
);
```

## 5. Run the project
Use the commands in `README.md`, or run it from an IDE:

1. Open the `src/main` folder as the source root.
2. Add `lib/mysql-connector-j-26.10.0.jar` to the classpath.
3. Run `com.harvesthub.Main`.

The source files use the package names `com.harvesthub`, `com.harvesthub.db`,
`com.harvesthub.model` and `com.harvesthub.service`, but they sit in `src/main`
instead of `src/main/java`.

## 6. File-by-file guide

| File | Responsibility | Concepts |
|---|---|---|
| Main.java | Menus, login/register navigation, farmer/customer actions | methods, Scanner, loops, switch, validation, Thread, Runnable, join |
| model/User.java | Represents a logged-in user | class, object, constructor, encapsulation |
| model/Product.java | Represents a product | class, object, constructor, getters, toString |
| db/DBConnection.java | Creates database connections | JDBC, DriverManager, Connection, static method |
| db/DatabaseSetup.java | Creates the database and tables at start | DDL, Statement, text blocks |
| service/AuthService.java | Role-specific registration and login | methods, PreparedStatement, ResultSet, try-with-resources, SQL exceptions |
| service/ProductService.java | Product CRUD, searching and sorting | ArrayList, List, Comparator, method references, JDBC |
| service/OrderService.java | Checkout, stock changes, order history | Map, synchronization, transactions, commit, rollback, PreparedStatement |
| service/OrderWorker.java | Runs checkout work on a separate thread | Runnable, Thread, run |
| lib/mysql-connector-j-26.10.0.jar | MySQL JDBC driver | JDBC driver on the classpath |

## 7. Project structure

```
HarvestHub/
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── src/main/
│   ├── Main.java
│   ├── db/
│   |   ├── DatabaseSetup.java
│   |   └── DBConnection.java
│   ├── model/
│   |   ├── Product.java
│   |   └── User.java
│   └── service/
│       ├── AuthService.java
│       └── OrderService.java
│       ├── OrderWorker.java
│       └── ProductSevice.java
├── PROJECT_GUIDE.md
└── README.md
```

## 8. Menus
The opening menu has separate options for customer login, farmer login,
customer registration and farmer registration. Login checks both the email,
password and expected role, so a farmer cannot enter through customer login.

**Farmer dashboard:** add product, view my products, search my products, update
product, delete product, view received orders, logout.

**Customer dashboard:** view all products, search products, sort by price, add to
cart, view cart, remove from cart, place order, view my orders, logout.

## 9. Database tables
- users: both account types, distinguished by role.
- products: farmer-owned product listings and stock.
- orders: one record for each successful customer order.
- order_items: product and quantity details for each order.

## 10. Multithreading and inventory safety
Checkout is executed by `OrderWorker`, which implements Runnable. Main starts
a separate Thread and calls join so that the console waits for the checkout
result before continuing.

OrderService uses a synchronized method to protect calls through the the orderworker service created by main thread to execute
service instance. More importantly, stock is reduced using a conditional SQL
UPDATE (`stock = stock - quantity WHERE stock >= quantity`) inside a database
transaction. If any item cannot be fulfilled, the transaction is rolled back.
The database update is the key protection against overselling across concurrent
database sessions.

Checkout steps:
1. `Main` copies the cart into a new `OrderWorker` and starts a thread.
2. `Main` calls `join()` and waits for the result.
3. `OrderWorker.run()` calls `OrderService.placeOrder()`.
4. `placeOrder()` turns off auto-commit, reads each price, writes the order and the order items.
5. Stock changes with the conditional update. No row change means too little stock, so the code throws an error and rolls back.
6. On success the transaction commits and the cart is cleared.

## 11. Important learning notes and limitations
- This is a learning/demo project. Passwords are currently stored as plain text.
  Do not use this authentication approach for a real deployed application.
  A real application must store salted password hashes.
- Database user name and password are written in the source code. Use a
  configuration file or environment variables in a deployed version.
- The current version uses a simple cart in memory. The cart is cleared on
  logout or after checkout; it is not persisted between application runs.
- Prices in `orders` and `order_items` show the price at checkout time. Later
  product price changes do not affect saved orders.
- The current worker thread demonstrates Runnable, start and join. A worker
  queue with wait/notify, thread pools, cancellation, daemon threads and
  priorities can be added as a later multithreading phase.
- The syllabus topics such as inheritance, interfaces, abstract classes,
  custom checked exceptions, wait/notify, StringBuffer, multidimensional arrays,
  Iterator/ListIterator, TreeMap/TreeSet, PriorityQueue and full thread lifecycle
  demonstrations are not all implemented in this starter version. They should
  be added deliberately in subsequent phases rather than forced into unrelated
  code.
- No license file is included yet. Add one before you use the code in other work.

## 12. Suggested manual test cases
1. Register a customer and log in using Customer Login.
2. Register a farmer and log in using Farmer Login.
3. Try a farmer account through Customer Login; it should be rejected.
4. Add a product as a farmer and verify it appears in the product list.
5. Update and delete a product as its owner.
6. Add a product to a customer cart and place an order.
7. Check that stock decreases and the order appears in order history.
8. Try to order more stock than is available; the order should roll back.
9. Search products and sort them by price.
