-- MySQL dump 10.13  Distrib 8.4.8, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: mtg_manager_test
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
-- Table structure for table `card_legalities`
--

DROP TABLE IF EXISTS `card_legalities`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `card_legalities` (
  `card_id` int NOT NULL,
  `format_name` varchar(50) NOT NULL,
  `legality_status` varchar(20) NOT NULL,
  PRIMARY KEY (`card_id`,`format_name`),
  KEY `idx_card_legalities_format_status` (`format_name`,`legality_status`),
  CONSTRAINT `fk_card_legalities_card` FOREIGN KEY (`card_id`) REFERENCES `cards` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `card_legalities`
--

LOCK TABLES `card_legalities` WRITE;
/*!40000 ALTER TABLE `card_legalities` DISABLE KEYS */;
INSERT INTO `card_legalities` VALUES (4,'alchemy','legal'),(6,'alchemy','legal'),(1,'alchemy','not_legal'),(2,'alchemy','not_legal'),(3,'alchemy','not_legal'),(5,'alchemy','not_legal'),(7,'alchemy','not_legal'),(8,'alchemy','not_legal'),(1,'brawl','legal'),(3,'brawl','legal'),(4,'brawl','legal'),(6,'brawl','legal'),(7,'brawl','legal'),(2,'brawl','not_legal'),(5,'brawl','not_legal'),(8,'brawl','not_legal'),(5,'commander','banned'),(1,'commander','legal'),(2,'commander','legal'),(3,'commander','legal'),(4,'commander','legal'),(6,'commander','legal'),(7,'commander','legal'),(8,'commander','legal'),(1,'competitivebrawl','legal'),(3,'competitivebrawl','legal'),(4,'competitivebrawl','legal'),(6,'competitivebrawl','legal'),(7,'competitivebrawl','legal'),(2,'competitivebrawl','not_legal'),(5,'competitivebrawl','not_legal'),(8,'competitivebrawl','not_legal'),(2,'duel','banned'),(5,'duel','banned'),(1,'duel','legal'),(4,'duel','legal'),(6,'duel','legal'),(7,'duel','legal'),(8,'duel','legal'),(3,'duel','restricted'),(4,'future','legal'),(6,'future','legal'),(1,'future','not_legal'),(2,'future','not_legal'),(3,'future','not_legal'),(5,'future','not_legal'),(7,'future','not_legal'),(8,'future','not_legal'),(1,'gladiator','legal'),(3,'gladiator','legal'),(4,'gladiator','legal'),(6,'gladiator','legal'),(7,'gladiator','legal'),(2,'gladiator','not_legal'),(5,'gladiator','not_legal'),(8,'gladiator','not_legal'),(1,'historic','legal'),(3,'historic','legal'),(4,'historic','legal'),(6,'historic','legal'),(7,'historic','legal'),(2,'historic','not_legal'),(5,'historic','not_legal'),(8,'historic','not_legal'),(2,'legacy','banned'),(5,'legacy','banned'),(1,'legacy','legal'),(3,'legacy','legal'),(4,'legacy','legal'),(6,'legacy','legal'),(7,'legacy','legal'),(8,'legacy','legal'),(1,'modern','legal'),(3,'modern','legal'),(4,'modern','legal'),(6,'modern','legal'),(7,'modern','legal'),(8,'modern','legal'),(2,'modern','not_legal'),(5,'modern','not_legal'),(2,'oathbreaker','banned'),(5,'oathbreaker','banned'),(1,'oathbreaker','legal'),(3,'oathbreaker','legal'),(4,'oathbreaker','legal'),(6,'oathbreaker','legal'),(7,'oathbreaker','legal'),(8,'oathbreaker','legal'),(1,'oldschool','not_legal'),(2,'oldschool','not_legal'),(3,'oldschool','not_legal'),(4,'oldschool','not_legal'),(5,'oldschool','not_legal'),(6,'oldschool','not_legal'),(7,'oldschool','not_legal'),(8,'oldschool','not_legal'),(1,'pauper','legal'),(4,'pauper','legal'),(8,'pauper','legal'),(2,'pauper','not_legal'),(3,'pauper','not_legal'),(5,'pauper','not_legal'),(6,'pauper','not_legal'),(7,'pauper','not_legal'),(1,'paupercommander','legal'),(4,'paupercommander','legal'),(8,'paupercommander','legal'),(2,'paupercommander','not_legal'),(3,'paupercommander','not_legal'),(5,'paupercommander','not_legal'),(6,'paupercommander','not_legal'),(7,'paupercommander','not_legal'),(4,'penny','legal'),(6,'penny','legal'),(7,'penny','legal'),(1,'penny','not_legal'),(2,'penny','not_legal'),(3,'penny','not_legal'),(5,'penny','not_legal'),(8,'penny','not_legal'),(4,'pioneer','legal'),(6,'pioneer','legal'),(7,'pioneer','legal'),(1,'pioneer','not_legal'),(2,'pioneer','not_legal'),(3,'pioneer','not_legal'),(5,'pioneer','not_legal'),(8,'pioneer','not_legal'),(5,'predh','banned'),(1,'predh','legal'),(2,'predh','legal'),(4,'predh','legal'),(8,'predh','legal'),(3,'predh','not_legal'),(6,'predh','not_legal'),(7,'predh','not_legal'),(1,'premodern','legal'),(4,'premodern','legal'),(5,'premodern','legal'),(2,'premodern','not_legal'),(3,'premodern','not_legal'),(6,'premodern','not_legal'),(7,'premodern','not_legal'),(8,'premodern','not_legal'),(4,'standard','legal'),(6,'standard','legal'),(1,'standard','not_legal'),(2,'standard','not_legal'),(3,'standard','not_legal'),(5,'standard','not_legal'),(7,'standard','not_legal'),(8,'standard','not_legal'),(4,'standardbrawl','legal'),(6,'standardbrawl','legal'),(1,'standardbrawl','not_legal'),(2,'standardbrawl','not_legal'),(3,'standardbrawl','not_legal'),(5,'standardbrawl','not_legal'),(7,'standardbrawl','not_legal'),(8,'standardbrawl','not_legal'),(1,'timeless','legal'),(3,'timeless','legal'),(4,'timeless','legal'),(6,'timeless','legal'),(7,'timeless','legal'),(2,'timeless','not_legal'),(5,'timeless','not_legal'),(8,'timeless','not_legal'),(2,'tlr','banned'),(1,'tlr','legal'),(4,'tlr','legal'),(5,'tlr','legal'),(8,'tlr','legal'),(3,'tlr','not_legal'),(6,'tlr','not_legal'),(7,'tlr','not_legal'),(1,'vintage','legal'),(3,'vintage','legal'),(4,'vintage','legal'),(6,'vintage','legal'),(7,'vintage','legal'),(8,'vintage','legal'),(2,'vintage','restricted'),(5,'vintage','restricted');
/*!40000 ALTER TABLE `card_legalities` ENABLE KEYS */;
UNLOCK TABLES;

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
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cards`
--

LOCK TABLES `cards` WRITE;
/*!40000 ALTER TABLE `cards` DISABLE KEYS */;
INSERT INTO `cards` VALUES (1,'Counterspell',2,'Instant',20,'https://cards.scryfall.io/normal/front/4/f/4f616706-ec97-4923-bb1e-11a69fbaa1f8.jpg?1783909630','4f616706-ec97-4923-bb1e-11a69fbaa1f8','test-owner-1','uncommon','dsc','commander','normal',0,'Counter target spell.','en','1044055e-a362-4edb-8101-96655e15da95','cc187110-1148-4090-bbb8-e205694a39f5'),(2,'Sol Ring',1,'Artifact',20,'https://cards.scryfall.io/normal/front/f/c/fc817e07-c1f3-469f-9cf7-0945dea7400f.jpg?1793021181','fc817e07-c1f3-469f-9cf7-0945dea7400f','test-owner-1','uncommon','trc','commander','normal',0,'{T}: Add {C}{C}.','en','4b32b23d-5049-4133-bb3f-b3c868420aab','6ad8011d-3471-4369-9d68-b264cc027487'),(3,'Urza, Lord High Artificer',4,'Legendary Creature - Human Artificer',1,'https://cards.scryfall.io/normal/front/7/b/7b7a348a-51f7-4dc5-8fe7-1c70fea5e050.jpg?1783915686','7b7a348a-51f7-4dc5-8fe7-1c70fea5e050','test-owner-1','mythic','cmm','masters','normal',0,'When Urza enters, create a 0/0 colorless Construct artifact creature token with \\\"This token gets +1/+1 for each artifact you control.\\\"\\nTap an untapped artifact you control: Add {U}.\\n{5}: Shuffle your library, then exile the top card. Until end of turn, you may play that card without paying its mana cost.','en','4f604d59-5288-4534-8f83-22970f182ec9','e87906d2-db1a-4e19-b910-adb4eb339945'),(4,'Island',NULL,'Basic Land - Island',100,'https://cards.scryfall.io/normal/front/1/3/1335d293-3dd2-4f13-bd2c-22181f4528ee.jpg?1791578424','1335d293-3dd2-4f13-bd2c-22181f4528ee','test-owner-1','common','mdd','expansion','normal',0,'({T}: Add {U}.)','en','d21e40be-ed1b-44d8-9cb9-fd2ad4f1d66e','b2c6aa39-2d2a-459c-a555-fb48ba993373'),(5,'Tinker',3,'Sorcery',10,'https://cards.scryfall.io/normal/front/7/d/7da23b15-dfb8-4267-9b33-d7a4c035c434.jpg?1783946244','7da23b15-dfb8-4267-9b33-d7a4c035c434','test-owner-2','uncommon','ulg','expansion','normal',0,'As an additional cost to cast this spell, sacrifice an artifact.\\nSearch your library for an artifact card, put that card onto the battlefield, then shuffle.','en','1e422b2f-34fe-4e17-9528-226de9a43b5f','254878f0-be90-4653-a395-0c41258fceaf'),(6,'Omniscience',10,'Enchantment',2,'https://cards.scryfall.io/normal/front/d/3/d33d91d0-1506-45e4-9def-975bf901815e.jpg?1783909079','d33d91d0-1506-45e4-9def-975bf901815e','test-owner-2','mythic','fdn','core','normal',0,'You may cast spells from your hand without paying their mana costs.','en','c9b5109b-7cbb-4d5a-aba9-6cdf71bed7ab','730e39e6-c61d-48b5-8827-bfd952bf1be7'),(7,'Jace, Wielder of Mysteries',4,'Legendary Planeswalker - Jace',1,'https://cards.scryfall.io/normal/front/6/a/6adb7d73-4482-4930-8497-cffd169b57e2.jpg?1783933463','6adb7d73-4482-4930-8497-cffd169b57e2','test-owner-2','rare','war','expansion','normal',0,'If you would draw a card while your library has no cards in it, you win the game instead.\\n+1: Target player mills two cards. Draw a card.\\nÃ¢Ë†â€™8: Draw seven cards. Then if your library has no cards in it, you win the game.','en','1041a265-9b4f-49a1-8109-8a72f4a8f403','5277a68e-1ceb-4b40-8e10-3d0564f5d7be'),(8,'Welding Jar',0,'Artifact',8,'https://cards.scryfall.io/normal/front/2/7/275ec0c4-1c59-4818-9999-b2389d17c2e7.jpg?1783930088','275ec0c4-1c59-4818-9999-b2389d17c2e7','test-owner-2','uncommon','2xm','masters','normal',0,'Sacrifice this artifact: Regenerate target artifact.','en','11248642-ce90-46e4-8e65-f361da71411d','e4a6c421-bef1-4360-a2dc-ae9c61d86b2f');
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

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `cognito_sub` varchar(255) NOT NULL,
  `user_name` varchar(255) NOT NULL,
  `email` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_cognito_sub` (`cognito_sub`),
  UNIQUE KEY `uk_users_user_name` (`user_name`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'test-sub-tim','tim','thamilton12@madisoncollege.edu'),(2,'test-owner-1','urza','urza@planeswalker.com'),(3,'test-owner-2','mishra','mishra@planeswalker.com');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-13 13:50:26
