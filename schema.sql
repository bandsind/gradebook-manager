-- MySQL dump 10.13  Distrib 8.0.46, for Linux (x86_64)
--
-- Host: 127.0.0.1    Database: gradebook
-- ------------------------------------------------------
-- Server version	8.0.46-0ubuntu0.24.04.5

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
-- Current Database: `gradebook`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `gradebook` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `gradebook`;

--
-- Table structure for table `ASSIGNMENT`
--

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
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `CATEGORY`
--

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
-- Table structure for table `CLASS`
--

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
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ENROLLMENT`
--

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
-- Table structure for table `GRADES`
--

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
-- Table structure for table `STUDENT`
--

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
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-11-16 18:17:13
