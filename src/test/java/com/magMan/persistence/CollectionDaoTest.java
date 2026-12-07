package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.scryfall.ScryfallSearchCriteria;
import com.magMan.scryfall.SearchFilterTerm;
import com.magMan.util.Database;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CollectionDaoTest {

    private static final String OWNER_ONE = "test-owner-1";
    private static final String OWNER_TWO = "test-owner-2";

    private CollectionDao collectionDao;
    private GenericDao<Card> cardDao;

    @BeforeEach
    void setUp() {
        collectionDao = new CollectionDao();
        cardDao = new GenericDao<>(Card.class);
        Database.getInstance().runSQL("cleanDB.sql");
    }

    @Test
    void searchCollectionEmptyCriteriaReturnsAllOwnerCardsSorted() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        List<Card> results = collectionDao.searchCollection(OWNER_ONE, criteria);

        assertEquals(4, results.size());
        assertEquals("Counterspell", results.get(0).getCardName());
        assertEquals("Island", results.get(1).getCardName());
        assertEquals("Sol Ring", results.get(2).getCardName());
        assertEquals("Urza, Lord High Artificer", results.get(3).getCardName());
    }

    @Test
    void searchCollectionInvalidOwnerReturnsEmptyList() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        assertTrue(collectionDao.searchCollection(null, criteria).isEmpty());
        assertTrue(collectionDao.searchCollection("   ", criteria).isEmpty());
        assertTrue(collectionDao.searchCollection("non-existent-owner", criteria).isEmpty());
    }

    @Test
    void searchCollectionPartialNameSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setName("in");
        criteria.setExactName(false);

        List<Card> results = collectionDao.searchCollection(OWNER_TWO, criteria);
        assertEquals(2, results.size());
        assertEquals("Tinker", results.get(0).getCardName());
        assertEquals("Welding Jar", results.get(1).getCardName());
    }

    @Test
    void searchCollectionExactNameSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setName("counterspell");
        criteria.setExactName(true);

        List<Card> exactMatch = collectionDao.searchCollection(OWNER_ONE, criteria);
        assertEquals(1, exactMatch.size());
        assertEquals("Counterspell", exactMatch.get(0).getCardName());

        criteria.setName("Counter");
        assertTrue(collectionDao.searchCollection(OWNER_ONE, criteria).isEmpty());
    }

    @Test
    void searchCollectionMultipleSetCodesSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setSetCodeTerms(List.of(
                new SearchFilterTerm("dsc", false, false),
                new SearchFilterTerm("cmm", false, true)
        ));

        List<Card> results = collectionDao.searchCollection(OWNER_ONE, criteria);
        assertEquals(2, results.size());
        assertEquals("Counterspell", results.get(0).getCardName());
        assertEquals("Urza, Lord High Artificer", results.get(1).getCardName());
    }

    @Test
    void searchCollectionMultipleRaritiesSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("mythic", false, false),
                new SearchFilterTerm("rare", false, true)
        ));

        List<Card> results = collectionDao.searchCollection(OWNER_TWO, criteria);
        assertEquals(2, results.size());
        assertEquals("Jace, Wielder of Mysteries", results.get(0).getCardName());
        assertEquals("Omniscience", results.get(1).getCardName());
    }

    @Test
    void searchCollectionNegatedRaritySuccess() {
        // OWNER_TWO has: Jace (rare), Omniscience (mythic), Tinker (uncommon), Welding Jar (common)
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("mythic", true, false)
        ));

        List<Card> results = collectionDao.searchCollection(OWNER_TWO, criteria);
        assertEquals(3, results.size());
        assertEquals("Jace, Wielder of Mysteries", results.get(0).getCardName());
        assertEquals("Tinker", results.get(1).getCardName());
        assertEquals("Welding Jar", results.get(2).getCardName());
    }

    @Test
    void searchCollectionOracleTextSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setOracleText("without paying their mana costs");

        List<Card> results = collectionDao.searchCollection(OWNER_TWO, criteria);
        assertEquals(1, results.size());
        assertEquals("Omniscience", results.get(0).getCardName());
    }

    @Test
    void searchCollectionSuperTypeSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setSuperTypeTerms(List.of(new SearchFilterTerm("legendary", false, false)));

        List<Card> results = collectionDao.searchCollection(OWNER_ONE, criteria);
        assertEquals(1, results.size());
        assertEquals("Urza, Lord High Artificer", results.get(0).getCardName());
    }

    @Test
    void searchCollectionTypeAndSubtypeGathererLogicSuccess() {
        // OWNER_ONE cards:
        // Counterspell (Instant), Island (Basic Land - Island), Sol Ring (Artifact), Urza (Legendary Creature - Human Artificer)
        ScryfallSearchCriteria orCriteria = new ScryfallSearchCriteria();
        orCriteria.setCardTypeTerms(List.of(
                new SearchFilterTerm("Instant", false, false),
                new SearchFilterTerm("Artifact", false, true)
        ));

        List<Card> instantOrArtifact = collectionDao.searchCollection(OWNER_ONE, orCriteria);
        assertEquals(2, instantOrArtifact.size());
        assertEquals("Counterspell", instantOrArtifact.get(0).getCardName());
        assertEquals("Sol Ring", instantOrArtifact.get(1).getCardName());

        // Subtype IS Human AND NOT Wizard -> matches Urza (Human Artificer)
        ScryfallSearchCriteria subTypeCriteria = new ScryfallSearchCriteria();
        subTypeCriteria.setSubTypeTerms(List.of(
                new SearchFilterTerm("Human", false, false),
                new SearchFilterTerm("Wizard", true, false)
        ));

        List<Card> humanNotWizard = collectionDao.searchCollection(OWNER_ONE, subTypeCriteria);
        assertEquals(1, humanNotWizard.size());
        assertEquals("Urza, Lord High Artificer", humanNotWizard.get(0).getCardName());
    }

    @Test
    void searchCollectionCombinedFiltersSuccess() {
        ScryfallSearchCriteria criteria = new ScryfallSearchCriteria();
        criteria.setOracleText("Add {C}{C}");
        criteria.setSetCodeTerms(List.of(
                new SearchFilterTerm("dsc", false, false),
                new SearchFilterTerm("trc", false, true),
                new SearchFilterTerm("cmm", false, true)
        ));
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("uncommon", false, false)
        ));

        List<Card> results = collectionDao.searchCollection(OWNER_ONE, criteria);
        assertEquals(1, results.size());
        assertEquals("Sol Ring", results.get(0).getCardName());
    }

    @Test
    void searchCollectionIncludeTogglesSuccess() {
        // Insert an extra token card, a variation card, and a Japanese card for OWNER_ONE
        Card tokenCard = new Card("Construct", null, "Token Artifact Creature - Construct", 1);
        tokenCard.setOwnerId(OWNER_ONE);
        tokenCard.setScryfallUuid("token-uuid-1");
        tokenCard.setCardSetType("token");
        tokenCard.setCardLayout("token");
        cardDao.insert(tokenCard);

        Card variationCard = new Card("Sol Ring", 1, "Artifact", 1);
        variationCard.setOwnerId(OWNER_ONE);
        variationCard.setScryfallUuid("variation-uuid-1");
        variationCard.setCardIsVariation(true);
        variationCard.setScryfallOracleId("6ad8011d-3471-4369-9d68-b264cc027487");
        cardDao.insert(variationCard);

        Card japaneseCard = new Card("Counterspell", 2, "Instant", 1);
        japaneseCard.setOwnerId(OWNER_ONE);
        japaneseCard.setScryfallUuid("jp-uuid-1");
        japaneseCard.setCardLanguage("ja");
        japaneseCard.setScryfallOracleId("cc187110-1148-4090-bbb8-e205694a39f5");
        cardDao.insert(japaneseCard);

        // Default criteria excludes extras, variations, and non-English cards (returns original 4)
        ScryfallSearchCriteria defaultCriteria = new ScryfallSearchCriteria();
        defaultCriteria.setUniqueMode("prints");
        assertEquals(4, collectionDao.searchCollection(OWNER_ONE, defaultCriteria).size());

        // Enabling all three include flags returns all 7 printings
        ScryfallSearchCriteria includeAllCriteria = new ScryfallSearchCriteria();
        includeAllCriteria.setUniqueMode("prints");
        includeAllCriteria.setIncludeExtras(true);
        includeAllCriteria.setIncludeVariations(true);
        includeAllCriteria.setIncludeMultilingual(true);
        assertEquals(7, collectionDao.searchCollection(OWNER_ONE, includeAllCriteria).size());
    }

    @Test
    void searchCollectionUniqueModesSuccess() {
        // Insert a second printing of Counterspell with the same Oracle ID but different Art/Illustration ID
        Card altArtCounterspell = new Card("Counterspell", 2, "Instant", 2);
        altArtCounterspell.setOwnerId(OWNER_ONE);
        altArtCounterspell.setScryfallUuid("alt-art-counterspell-uuid");
        altArtCounterspell.setScryfallOracleId("cc187110-1148-4090-bbb8-e205694a39f5");
        altArtCounterspell.setIllustrationId("different-illustration-uuid");
        cardDao.insert(altArtCounterspell);

        // "cards" mode collapses by scryfallOracleId -> 4 unique cards
        ScryfallSearchCriteria uniqueCards = new ScryfallSearchCriteria();
        uniqueCards.setUniqueMode("cards");
        assertEquals(4, collectionDao.searchCollection(OWNER_ONE, uniqueCards).size());

        // "art" mode keeps distinct illustrationIds -> 5 unique artworks
        ScryfallSearchCriteria uniqueArt = new ScryfallSearchCriteria();
        uniqueArt.setUniqueMode("art");
        assertEquals(5, collectionDao.searchCollection(OWNER_ONE, uniqueArt).size());

        // "prints" mode keeps all printings -> 5 printings
        ScryfallSearchCriteria uniquePrints = new ScryfallSearchCriteria();
        uniquePrints.setUniqueMode("prints");
        assertEquals(5, collectionDao.searchCollection(OWNER_ONE, uniquePrints).size());
    }

    @Test
    void searchCollectionSingleAndNegatedLegalitySuccess() {
        // OWNER_ONE: only Sol Ring is restricted in vintage
        ScryfallSearchCriteria restrictedVintage = new ScryfallSearchCriteria();
        restrictedVintage.setLegalityTerms(List.of(
                new SearchFilterTerm("restricted:vintage", false, false)
        ));

        List<Card> vintageRestricted = collectionDao.searchCollection(OWNER_ONE, restrictedVintage);
        assertEquals(1, vintageRestricted.size());
        assertEquals("Sol Ring", vintageRestricted.get(0).getCardName());

        // OWNER_TWO: Tinker is banned in commander; NOT banned in commander returns Jace, Omniscience, Welding Jar
        ScryfallSearchCriteria notBannedCommander = new ScryfallSearchCriteria();
        notBannedCommander.setLegalityTerms(List.of(
                new SearchFilterTerm("banned:commander", true, false)
        ));

        List<Card> commanderNotBanned = collectionDao.searchCollection(OWNER_TWO, notBannedCommander);
        assertEquals(3, commanderNotBanned.size());
        assertEquals("Jace, Wielder of Mysteries", commanderNotBanned.get(0).getCardName());
        assertEquals("Omniscience", commanderNotBanned.get(1).getCardName());
        assertEquals("Welding Jar", commanderNotBanned.get(2).getCardName());
    }

    @Test
    void searchCollectionCompoundAndOrLegalityLogicSuccess() {
        // OWNER_ONE: (IS legal in standard) OR (IS restricted in vintage) -> matches Island + Sol Ring
        ScryfallSearchCriteria orCriteria = new ScryfallSearchCriteria();
        orCriteria.setLegalityTerms(List.of(
                new SearchFilterTerm("legal:standard", false, false),
                new SearchFilterTerm("restricted:vintage", false, true)
        ));

        List<Card> standardOrRestricted = collectionDao.searchCollection(OWNER_ONE, orCriteria);
        assertEquals(2, standardOrRestricted.size());
        assertEquals("Island", standardOrRestricted.get(0).getCardName());
        assertEquals("Sol Ring", standardOrRestricted.get(1).getCardName());

        // OWNER_ONE: (IS legal in commander) AND (NOT legal in legacy) -> matches only Sol Ring (banned in legacy)
        ScryfallSearchCriteria andNotCriteria = new ScryfallSearchCriteria();
        andNotCriteria.setLegalityTerms(List.of(
                new SearchFilterTerm("legal:commander", false, false),
                new SearchFilterTerm("legal:legacy", true, false)
        ));

        List<Card> commanderButNotLegacy = collectionDao.searchCollection(OWNER_ONE, andNotCriteria);
        assertEquals(1, commanderButNotLegacy.size());
        assertEquals("Sol Ring", commanderButNotLegacy.get(0).getCardName());
    }

    @AfterAll
    static void cleanUp() {
        Database.getInstance().runSQL("cleanDB.sql");
    }
}
