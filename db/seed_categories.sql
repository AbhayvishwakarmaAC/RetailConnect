-- Optional starter categories for a new database (or add them from Admin > Categories).
USE retail_connect;
INSERT IGNORE INTO category (name) VALUES
 ('Grocery'), ('Dairy'), ('Bakery'), ('Personal Care'), ('Household'), ('Electronics'), ('Other');
