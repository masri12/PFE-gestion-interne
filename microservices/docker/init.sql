-- Initialize all databases required by the microservices
CREATE DATABASE IF NOT EXISTS `users` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `reunions` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `interventions` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `notification` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `routine` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS `clients` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Grant full access to root on all databases
GRANT ALL PRIVILEGES ON `users`.* TO 'root'@'%';
GRANT ALL PRIVILEGES ON `reunions`.* TO 'root'@'%';
GRANT ALL PRIVILEGES ON `interventions`.* TO 'root'@'%';
GRANT ALL PRIVILEGES ON `notification`.* TO 'root'@'%';
GRANT ALL PRIVILEGES ON `routine`.* TO 'root'@'%';
GRANT ALL PRIVILEGES ON `clients`.* TO 'root'@'%';

FLUSH PRIVILEGES;
