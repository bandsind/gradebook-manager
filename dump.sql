-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: 127.0.0.1    Database: gradebook
-- ------------------------------------------------------
-- Server version	8.0.46-0ubuntu0.24.04.6

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `ASSIGNMENT`
--

DROP TABLE IF EXISTS `ASSIGNMENT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ASSIGNMENT` (
  `assignment_id` int NOT NULL AUTO_INCREMENT,
  `class_id` int NOT NULL,
  `category_name` varchar(50) NOT NULL,
  `name` varchar(100) NOT NULL,
  `description` text NOT NULL,
  `point_value` decimal(6,2) NOT NULL,
  PRIMARY KEY (`assignment_id`),
  UNIQUE KEY `uq_assignment_name` (`class_id`,`name`),
  UNIQUE KEY `uq_assignment_class` (`assignment_id`,`class_id`),
  KEY `fk_assignment_category` (`class_id`,`category_name`),
  CONSTRAINT `fk_assignment_category` FOREIGN KEY (`class_id`, `category_name`) REFERENCES `CATEGORY` (`class_id`, `name`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `chk_assignment_points` CHECK ((`point_value` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ASSIGNMENT`
--

LOCK TABLES `ASSIGNMENT` WRITE;
/*!40000 ALTER TABLE `ASSIGNMENT` DISABLE KEYS */;
INSERT INTO `ASSIGNMENT` VALUES (1,1,'Homework','HW1','Practice database keys',100.00),(4,5,'homework','HW1','First homework',100.00),(5,5,'homework','HW2','Second homework',100.00),(6,5,'exam','Midterm','Midterm exam',100.00),(7,5,'project','Project','Course project',100.00),(16,9,'Homework','HW1','Relational model and keys',100.00),(17,9,'Homework','HW2','SQL joins and subqueries',100.00),(18,9,'Exams','Midterm','Midterm examination',100.00),(19,9,'Project','CourseProject','Database application project',100.00);
/*!40000 ALTER TABLE `ASSIGNMENT` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `CATEGORY`
--

DROP TABLE IF EXISTS `CATEGORY`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `CATEGORY` (
  `class_id` int NOT NULL,
  `name` varchar(50) NOT NULL,
  `weight` decimal(6,2) NOT NULL,
  PRIMARY KEY (`class_id`,`name`),
  CONSTRAINT `fk_category_class` FOREIGN KEY (`class_id`) REFERENCES `CLASS` (`class_id`) ON DELETE CASCADE,
  CONSTRAINT `chk_category_weight` CHECK ((`weight` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `CATEGORY`
--

LOCK TABLES `CATEGORY` WRITE;
/*!40000 ALTER TABLE `CATEGORY` DISABLE KEYS */;
INSERT INTO `CATEGORY` VALUES (1,'Homework',40.00),(5,'EmptyTest',50.00),(5,'exam',40.00),(5,'homework',40.00),(5,'project',30.00),(9,'Exams',40.00),(9,'Homework',40.00),(9,'Project',20.00);
/*!40000 ALTER TABLE `CATEGORY` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `CLASS`
--

DROP TABLE IF EXISTS `CLASS`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `CLASS` (
  `class_id` int NOT NULL AUTO_INCREMENT,
  `course_number` varchar(10) NOT NULL,
  `term` varchar(10) NOT NULL,
  `section_number` int NOT NULL,
  `description` varchar(255) NOT NULL,
  PRIMARY KEY (`class_id`),
  UNIQUE KEY `uq_class_identity` (`course_number`,`term`,`section_number`),
  CONSTRAINT `chk_class_section` CHECK ((`section_number` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `CLASS`
--

LOCK TABLES `CLASS` WRITE;
/*!40000 ALTER TABLE `CLASS` DISABLE KEYS */;
INSERT INTO `CLASS` VALUES (1,'CS410','Fa26',1,'Introduction to Databases'),(3,'CS410','Fa26',2,'Second test section'),(4,'CS410','Sp27',1,'Spring test class'),(5,'TEST410','Fa26',1,'Grade calculation test'),(9,'CS510','Fa26',1,'Databases');
/*!40000 ALTER TABLE `CLASS` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ENROLLMENT`
--

DROP TABLE IF EXISTS `ENROLLMENT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ENROLLMENT` (
  `student_id` varchar(20) NOT NULL,
  `class_id` int NOT NULL,
  PRIMARY KEY (`student_id`,`class_id`),
  KEY `fk_enrollment_class` (`class_id`),
  CONSTRAINT `fk_enrollment_class` FOREIGN KEY (`class_id`) REFERENCES `CLASS` (`class_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_enrollment_student` FOREIGN KEY (`student_id`) REFERENCES `STUDENT` (`student_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ENROLLMENT`
--

LOCK TABLES `ENROLLMENT` WRITE;
/*!40000 ALTER TABLE `ENROLLMENT` DISABLE KEYS */;
INSERT INTO `ENROLLMENT` VALUES ('TEST001',1),('CHECK002',3),('TEST001',3),('TEST001',4),('REPORT001',5),('REPORT002',5),('104582631',9),('104593728',9),('104607352',9),('104618420',9),('104629531',9),('104630642',9),('104663975',9),('104696208',9),('104707319',9);
/*!40000 ALTER TABLE `ENROLLMENT` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `GRADES`
--

DROP TABLE IF EXISTS `GRADES`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `GRADES` (
  `student_id` varchar(20) NOT NULL,
  `class_id` int NOT NULL,
  `assignment_id` int NOT NULL,
  `points_earned` decimal(6,2) NOT NULL,
  PRIMARY KEY (`student_id`,`assignment_id`),
  KEY `fk_grades_enrollment` (`student_id`,`class_id`),
  KEY `fk_grades_assignment` (`assignment_id`,`class_id`),
  CONSTRAINT `fk_grades_assignment` FOREIGN KEY (`assignment_id`, `class_id`) REFERENCES `ASSIGNMENT` (`assignment_id`, `class_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_grades_enrollment` FOREIGN KEY (`student_id`, `class_id`) REFERENCES `ENROLLMENT` (`student_id`, `class_id`) ON DELETE CASCADE,
  CONSTRAINT `chk_grades_points` CHECK ((`points_earned` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `GRADES`
--

LOCK TABLES `GRADES` WRITE;
/*!40000 ALTER TABLE `GRADES` DISABLE KEYS */;
INSERT INTO `GRADES` VALUES ('104582631',9,16,107.00),('104582631',9,18,80.00),('104593728',9,16,0.00),('104618420',9,16,88.00),('104618420',9,18,76.00),('104629531',9,16,95.00),('104629531',9,18,91.00),('104663975',9,16,67.00),('REPORT001',5,4,90.00),('REPORT001',5,6,80.00),('REPORT002',5,4,0.00),('TEST001',1,1,105.00);
/*!40000 ALTER TABLE `GRADES` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `STUDENT`
--

DROP TABLE IF EXISTS `STUDENT`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `STUDENT` (
  `student_id` varchar(20) NOT NULL,
  `username` varchar(64) NOT NULL,
  `name` varchar(100) NOT NULL,
  PRIMARY KEY (`student_id`),
  UNIQUE KEY `uq_student_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `STUDENT`
--

LOCK TABLES `STUDENT` WRITE;
/*!40000 ALTER TABLE `STUDENT` DISABLE KEYS */;
INSERT INTO `STUDENT` VALUES ('104582631','hkane','Kane, Harry'),('104593728','kmbappe','Mbappe, Kylian'),('104607352','lmessi','Messi, Lionel'),('104618420','cronaldo','Ronaldo, Cristiano'),('104629531','msalah','Salah, Mohamed'),('104630642','ehaaland','Haaland, Erling'),('104663975','vini','Junior, Vinicius'),('104696208','rlewandowski','Lewandowski, Robert'),('104707319','son','Son, Heung-min'),('CHECK002','enrollmentcheck','Test, Student'),('REPORT001','reportalice','Example, Alice'),('REPORT002','reportbob','Example, Bob'),('TEST001','teststudent','Example, Alexis');
/*!40000 ALTER TABLE `STUDENT` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-09 20:44:33
