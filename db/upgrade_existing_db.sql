-- Run ONCE, only if you already have a retail_connect database from the previous version.
-- Back it up first. Without this, placing orders and adding products will fail.
USE retail_connect;
ALTER TABLE customer_order DROP COLUMN total;
ALTER TABLE payment DROP COLUMN amount;
ALTER TABLE product DROP COLUMN has_image;
ALTER TABLE shopkeeper_verification DROP COLUMN shop_image_url, DROP COLUMN remarks;
