-- MySQL dump 10.13  Distrib 8.4.8, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: mtg_manager
-- ------------------------------------------------------
-- Server version	8.4.8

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
-- Table structure for table `cards`
--

DROP TABLE IF EXISTS `cards`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cards` (
  `id` int NOT NULL AUTO_INCREMENT,
  `cardName` varchar(255) NOT NULL,
  `cardCmc` int DEFAULT NULL,
  `cardType` varchar(100) NOT NULL,
  `cardQuantity` int NOT NULL,
  `imageUrl` varchar(2083) DEFAULT NULL,
  `scryfallUuid` varchar(64) DEFAULT NULL,
  `cardOwnerId` varchar(255) NOT NULL,
  `cardRarity` varchar(20) DEFAULT NULL,
  `cardSetCode` varchar(15) DEFAULT NULL,
  `cardSetType` varchar(40) DEFAULT NULL,
  `cardLayout` varchar(40) DEFAULT NULL,
  `cardIsVariation` tinyint(1) NOT NULL DEFAULT '0',
  `cardOracleRulesText` text,
  `cardLanguage` varchar(10) NOT NULL DEFAULT 'en',
  `illustrationId` varchar(64) DEFAULT NULL,
  `scryfallOracleId` varchar(64) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_cards_owner` (`cardOwnerId`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cards`
--

LOCK TABLES `cards` WRITE;
/*!40000 ALTER TABLE `cards` DISABLE KEYS */;
INSERT INTO `cards` VALUES (1,'Counterspell',2,'Instant',20,'https://cards.scryfall.io/normal/front/4/f/4f616706-ec97-4923-bb1e-11a69fbaa1f8.jpg?1783909630','4f616706-ec97-4923-bb1e-11a69fbaa1f8','test-owner-1','uncommon','dsc','commander','normal',0,'Counter target spell.','en','1044055e-a362-4edb-8101-96655e15da95','cc187110-1148-4090-bbb8-e205694a39f5'),(2,'Sol Ring',1,'Artifact',20,'https://cards.scryfall.io/normal/front/f/c/fc817e07-c1f3-469f-9cf7-0945dea7400f.jpg?1793021181','fc817e07-c1f3-469f-9cf7-0945dea7400f','test-owner-1','uncommon','trc','commander','normal',0,'{T}: Add {C}{C}.','en','4b32b23d-5049-4133-bb3f-b3c868420aab','6ad8011d-3471-4369-9d68-b264cc027487'),(3,'Urza, Lord High Artificer',4,'Legendary Creature - Human Artificer',1,'https://cards.scryfall.io/normal/front/7/b/7b7a348a-51f7-4dc5-8fe7-1c70fea5e050.jpg?1783915686','7b7a348a-51f7-4dc5-8fe7-1c70fea5e050','test-owner-1','mythic','cmm','masters','normal',0,'When Urza enters, create a 0/0 colorless Construct artifact creature token with \\\"This token gets +1/+1 for each artifact you control.\\\"\\nTap an untapped artifact you control: Add {U}.\\n{5}: Shuffle your library, then exile the top card. Until end of turn, you may play that card without paying its mana cost.','en','4f604d59-5288-4534-8f83-22970f182ec9','e87906d2-db1a-4e19-b910-adb4eb339945'),(4,'Island',NULL,'Basic Land - Island',100,'https://cards.scryfall.io/normal/front/1/3/1335d293-3dd2-4f13-bd2c-22181f4528ee.jpg?1791578424','1335d293-3dd2-4f13-bd2c-22181f4528ee','test-owner-1','common','mdd','expansion','normal',0,'({T}: Add {U}.)','en','d21e40be-ed1b-44d8-9cb9-fd2ad4f1d66e','b2c6aa39-2d2a-459c-a555-fb48ba993373'),(5,'Tinker',3,'Sorcery',10,'https://cards.scryfall.io/normal/front/7/d/7da23b15-dfb8-4267-9b33-d7a4c035c434.jpg?1783946244','7da23b15-dfb8-4267-9b33-d7a4c035c434','test-owner-2','uncommon','ulg','expansion','normal',0,'As an additional cost to cast this spell, sacrifice an artifact.\\nSearch your library for an artifact card, put that card onto the battlefield, then shuffle.','en','1e422b2f-34fe-4e17-9528-226de9a43b5f','254878f0-be90-4653-a395-0c41258fceaf'),(6,'Omniscience',10,'Enchantment',2,'https://cards.scryfall.io/normal/front/d/3/d33d91d0-1506-45e4-9def-975bf901815e.jpg?1783909079','d33d91d0-1506-45e4-9def-975bf901815e','test-owner-2','mythic','fdn','core','normal',0,'You may cast spells from your hand without paying their mana costs.','en','c9b5109b-7cbb-4d5a-aba9-6cdf71bed7ab','730e39e6-c61d-48b5-8827-bfd952bf1be7'),(7,'Jace, Wielder of Mysteries',4,'Legendary Planeswalker - Jace',1,'https://cards.scryfall.io/normal/front/6/a/6adb7d73-4482-4930-8497-cffd169b57e2.jpg?1783933463','6adb7d73-4482-4930-8497-cffd169b57e2','test-owner-2','rare','war','expansion','normal',0,'If you would draw a card while your library has no cards in it, you win the game instead.\\n+1: Target player mills two cards. Draw a card.\\n−8: Draw seven cards. Then if your library has no cards in it, you win the game.','en','1041a265-9b4f-49a1-8109-8a72f4a8f403','5277a68e-1ceb-4b40-8e10-3d0564f5d7be'),(8,'Welding Jar',0,'Artifact',8,'https://cards.scryfall.io/normal/front/2/7/275ec0c4-1c59-4818-9999-b2389d17c2e7.jpg?1783930088','275ec0c4-1c59-4818-9999-b2389d17c2e7','test-owner-2','uncommon','2xm','masters','normal',0,'Sacrifice this artifact: Regenerate target artifact.','en','11248642-ce90-46e4-8e65-f361da71411d','e4a6c421-bef1-4360-a2dc-ae9c61d86b2f');
/*!40000 ALTER TABLE `cards` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rulings`
--

DROP TABLE IF EXISTS `rulings`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rulings` (
  `id` int NOT NULL AUTO_INCREMENT,
  `ruling_date` date DEFAULT NULL,
  `ruling_text` varchar(1000) DEFAULT NULL,
  `card_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `rulings_cards_id_fk` (`card_id`),
  CONSTRAINT `rulings_cards_id_fk` FOREIGN KEY (`card_id`) REFERENCES `cards` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rulings`
--

LOCK TABLES `rulings` WRITE;
/*!40000 ALTER TABLE `rulings` DISABLE KEYS */;
INSERT INTO `rulings` VALUES (1,'2022-12-08','If a spell has X in its mana cost, you must choose 0 as the value of X when casting it without paying its mana cost.',3),(2,'2004-10-04','Because the \"search\" requires you to find a card with certain characteristics, you don\'t have to find the card if you don\'t want to.',5),(3,'2018-07-13','If a spell has X in its mana cost, you must choose 0 as the value of X when casting it without paying its mana cost.',6),(4,'2019-05-03','If for some reason you can\'t win the game (because your opponent controls Platinum Angel, for example), you won\'t lose for having tried to draw a card from a library with no cards in it.  The draw was still replaced.',7),(5,'2022-12-08','You can tap any untapped artifact you control to pay the cost of the mana ability, including an artifact creature you haven\'t controlled continuously since the beginning of your most recent turn.  Tapping an Equipment this way won\'t affect its abilities or the equipped creature.',3),(6,'2018-07-13','Once you cast Omniscience, if it\'s your turn, you\'ll have priority immediately after it resolves.  You can cast another spell before any player can attempt to remove Omniscience with spells or abilities.',6);
/*!40000 ALTER TABLE `rulings` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-04 16:35:45
