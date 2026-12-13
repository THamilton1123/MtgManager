package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.entity.User;
import com.magMan.scryfall.SearchCriteria;
import com.magMan.scryfall.SearchFilterTerm;
import com.magMan.util.Database;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CollectionServiceTest {

    private static final String OWNER_ONE = "test-owner-1";
    private static final String OWNER_TWO = "test-owner-2";

    private CollectionService collectionService;
    private GenericDao<Card> cardDao;
    private GenericDao<User> userDao;

    /**
     * Initializes fresh {@link CollectionService} and {@link GenericDao} instances for {@link Card}
     * and resets the test database by executing {@code cleanDB.sql} before each JUnit test.
     */
    @BeforeEach
    void setUp() {
        collectionService = new CollectionService();
        cardDao = new GenericDao<>(Card.class);
        userDao = new GenericDao<>(User.class);
        Database.getInstance().runSQL("cleanDB.sql");
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} with an empty {@link SearchCriteria}
     * returns all {@link Card} records belonging to the specified owner, sorted alphabetically
     * by card name.
     */
    @Test
    void searchCollectionEmptyCriteriaReturnsAllOwnerCardsSorted() {
        SearchCriteria criteria = new SearchCriteria();
        List<Card> results = collectionService.searchCollection(OWNER_ONE, criteria);

        assertEquals(4, results.size());
        assertEquals("Counterspell", results.get(0).getCardName());
        assertEquals("Island", results.get(1).getCardName());
        assertEquals("Sol Ring", results.get(2).getCardName());
        assertEquals("Urza, Lord High Artificer", results.get(3).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} returns an empty list when
     * provided with a {@code null}, blank, or non-existent {@code ownerId}.
     */
    @Test
    void searchCollectionInvalidOwnerReturnsEmptyList() {
        SearchCriteria criteria = new SearchCriteria();
        assertTrue(collectionService.searchCollection(null, criteria).isEmpty());
        assertTrue(collectionService.searchCollection("   ", criteria).isEmpty());
        assertTrue(collectionService.searchCollection("non-existent-owner", criteria).isEmpty());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} performs a case-insensitive
     * partial substring search on {@code cardName} when {@code exactName} is {@code false},
     * returning all matching cards for the specified owner in alphabetical order.
     */
    @Test
    void searchCollectionPartialNameSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("in");
        criteria.setExactName(false);

        List<Card> results = collectionService.searchCollection(OWNER_TWO, criteria);
        assertEquals(2, results.size());
        assertEquals("Tinker", results.get(0).getCardName());
        assertEquals("Welding Jar", results.get(1).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} enforces case-insensitive exact
     * matching on {@code cardName} when {@code exactName} is {@code true}, matching the full
     * card name while excluding partial substrings.
     */
    @Test
    void searchCollectionExactNameSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("counterspell");
        criteria.setExactName(true);

        List<Card> exactMatch = collectionService.searchCollection(OWNER_ONE, criteria);
        assertEquals(1, exactMatch.size());
        assertEquals("Counterspell", exactMatch.get(0).getCardName());

        criteria.setName("Counter");
        assertTrue(collectionService.searchCollection(OWNER_ONE, criteria).isEmpty());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} filters by multiple {@code OR}-joined
     * set code {@link SearchFilterTerm} criteria ({@code "dsc"} OR {@code "cmm"}), returning all
     * matching cards belonging to the specified owner in alphabetical order.
     */
    @Test
    void searchCollectionMultipleSetCodesSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setSetCodeTerms(List.of(
                new SearchFilterTerm("dsc", false, false),
                new SearchFilterTerm("cmm", false, true)
        ));

        List<Card> results = collectionService.searchCollection(OWNER_ONE, criteria);
        assertEquals(2, results.size());
        assertEquals("Counterspell", results.get(0).getCardName());
        assertEquals("Urza, Lord High Artificer", results.get(1).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} filters by multiple {@code OR}-joined
     * rarity {@link SearchFilterTerm} criteria ({@code "mythic"} OR {@code "rare"}), returning
     * all matching cards belonging to the specified owner in alphabetical order.
     */
    @Test
    void searchCollectionMultipleRaritiesSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("mythic", false, false),
                new SearchFilterTerm("rare", false, true)
        ));

        List<Card> results = collectionService.searchCollection(OWNER_TWO, criteria);
        assertEquals(2, results.size());
        assertEquals("Jace, Wielder of Mysteries", results.get(0).getCardName());
        assertEquals("Omniscience", results.get(1).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} excludes cards matching a negated
     * rarity {@link SearchFilterTerm} ({@code NOT "mythic"}), returning the remaining cards
     * belonging to the specified owner in alphabetical order.
     */
    @Test
    void searchCollectionNegatedRaritySuccess() {
        // OWNER_TWO has: Jace (rare), Omniscience (mythic), Tinker (uncommon), Welding Jar (common)
        SearchCriteria criteria = new SearchCriteria();
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("mythic", true, false)
        ));

        List<Card> results = collectionService.searchCollection(OWNER_TWO, criteria);
        assertEquals(3, results.size());
        assertEquals("Jace, Wielder of Mysteries", results.get(0).getCardName());
        assertEquals("Tinker", results.get(1).getCardName());
        assertEquals("Welding Jar", results.get(2).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} filters cards by a case-insensitive
     * Oracle rules text substring match ({@code "without paying their mana costs"}) and returns
     * the expected matching card for the specified owner.
     */
    @Test
    void searchCollectionOracleTextSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setOracleText("without paying their mana costs");

        List<Card> results = collectionService.searchCollection(OWNER_TWO, criteria);
        assertEquals(1, results.size());
        assertEquals("Omniscience", results.get(0).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} filters cards by a supertype
     * {@link SearchFilterTerm} ({@code "legendary"}) and returns the expected matching card
     * belonging to the specified owner.
     */
    @Test
    void searchCollectionSuperTypeSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setSuperTypeTerms(List.of(new SearchFilterTerm("legendary", false, false)));

        List<Card> results = collectionService.searchCollection(OWNER_ONE, criteria);
        assertEquals(1, results.size());
        assertEquals("Urza, Lord High Artificer", results.get(0).getCardName());
    }

    /**
     * Verifies Gatherer-style boolean filtering across card types and subtypes in
     * {@link CollectionService#searchCollection}, confirming both {@code OR}-joined card type
     * matching ({@code Instant OR Artifact}) and combined positive/negated subtype filtering
     * ({@code IS Human AND NOT Wizard}).
     */
    @Test
    void searchCollectionTypeAndSubtypeGathererLogicSuccess() {
        // OWNER_ONE cards:
        // Counterspell (Instant), Island (Basic Land - Island), Sol Ring (Artifact), Urza (Legendary Creature - Human Artificer)
        SearchCriteria orCriteria = new SearchCriteria();
        orCriteria.setCardTypeTerms(List.of(
                new SearchFilterTerm("Instant", false, false),
                new SearchFilterTerm("Artifact", false, true)
        ));

        List<Card> instantOrArtifact = collectionService.searchCollection(OWNER_ONE, orCriteria);
        assertEquals(2, instantOrArtifact.size());
        assertEquals("Counterspell", instantOrArtifact.get(0).getCardName());
        assertEquals("Sol Ring", instantOrArtifact.get(1).getCardName());

        // Subtype IS Human AND NOT Wizard -> matches Urza (Human Artificer)
        SearchCriteria subTypeCriteria = new SearchCriteria();
        subTypeCriteria.setSubTypeTerms(List.of(
                new SearchFilterTerm("Human", false, false),
                new SearchFilterTerm("Wizard", true, false)
        ));

        List<Card> humanNotWizard = collectionService.searchCollection(OWNER_ONE, subTypeCriteria);
        assertEquals(1, humanNotWizard.size());
        assertEquals("Urza, Lord High Artificer", humanNotWizard.get(0).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} accurately combines multiple
     * simultaneous search criteria—Oracle rules text substring matching ({@code "Add {C}{C}"}),
     * {@code OR}-joined set codes ({@code "dsc"}, {@code "trc"}, or {@code "cmm"}), and rarity
     * filtering ({@code "uncommon"})—to return the single expected matching card.
     */
    @Test
    void searchCollectionCombinedFiltersSuccess() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setOracleText("Add {C}{C}");
        criteria.setSetCodeTerms(List.of(
                new SearchFilterTerm("dsc", false, false),
                new SearchFilterTerm("trc", false, true),
                new SearchFilterTerm("cmm", false, true)
        ));
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("uncommon", false, false)
        ));

        List<Card> results = collectionService.searchCollection(OWNER_ONE, criteria);
        assertEquals(1, results.size());
        assertEquals("Sol Ring", results.get(0).getCardName());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} honors the global inclusion toggles
     * ({@code includeExtras}, {@code includeVariations}, and {@code includeMultilingual}),
     * excluding tokens, card variations, and non-English printings by default while returning
     * them when all three flags are enabled.
     */
    @Test
    void searchCollectionIncludeTogglesSuccess() {
        User ownerOne = userDao.getById(2);

        // Insert an extra token card, a variation card, and a Japanese card for OWNER_ONE
        Card tokenCard = new Card("Construct", null, "Token Artifact Creature - Construct", 1);
        tokenCard.setUser(ownerOne);
        tokenCard.setScryfallUuid("token-uuid-1");
        tokenCard.setCardSetType("token");
        tokenCard.setCardLayout("token");
        cardDao.insert(tokenCard);

        Card variationCard = new Card("Sol Ring", 1, "Artifact", 1);
        variationCard.setUser(ownerOne);
        variationCard.setScryfallUuid("variation-uuid-1");
        variationCard.setCardIsVariation(true);
        variationCard.setScryfallOracleId("6ad8011d-3471-4369-9d68-b264cc027487");
        cardDao.insert(variationCard);

        Card japaneseCard = new Card("Counterspell", 2, "Instant", 1);
        japaneseCard.setUser(ownerOne);
        japaneseCard.setScryfallUuid("jp-uuid-1");
        japaneseCard.setCardLanguage("ja");
        japaneseCard.setScryfallOracleId("cc187110-1148-4090-bbb8-e205694a39f5");
        cardDao.insert(japaneseCard);

        // Default criteria excludes extras, variations, and non-English cards (returns original 4)
        SearchCriteria defaultCriteria = new SearchCriteria();
        defaultCriteria.setUniqueMode("prints");
        assertEquals(4, collectionService.searchCollection(OWNER_ONE, defaultCriteria).size());

        // Enabling all three include flags returns all 7 printings
        SearchCriteria includeAllCriteria = new SearchCriteria();
        includeAllCriteria.setUniqueMode("prints");
        includeAllCriteria.setIncludeExtras(true);
        includeAllCriteria.setIncludeVariations(true);
        includeAllCriteria.setIncludeMultilingual(true);
        assertEquals(7, collectionService.searchCollection(OWNER_ONE, includeAllCriteria).size());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} applies Scryfall-style deduplication
     * modes accurately across a user's collection: collapsing duplicate printings by
     * {@code scryfallOracleId} in {@code "cards"} mode, collapsing by {@code illustrationId}
     * in {@code "art"} mode, and returning every distinct printing row in {@code "prints"} mode.
     */
    @Test
    void searchCollectionUniqueModesSuccess() {
        User ownerOne = userDao.getById(2);

        // Insert a second printing of Counterspell with the same Oracle ID but different Art/Illustration ID
        Card altArtCounterspell = new Card("Counterspell", 2, "Instant", 2);
        altArtCounterspell.setUser(ownerOne);
        altArtCounterspell.setScryfallUuid("alt-art-counterspell-uuid");
        altArtCounterspell.setScryfallOracleId("cc187110-1148-4090-bbb8-e205694a39f5");
        altArtCounterspell.setIllustrationId("different-illustration-uuid");
        cardDao.insert(altArtCounterspell);

        // "cards" mode collapses by scryfallOracleId -> 4 unique cards
        SearchCriteria uniqueCards = new SearchCriteria();
        uniqueCards.setUniqueMode("cards");
        assertEquals(4, collectionService.searchCollection(OWNER_ONE, uniqueCards).size());

        // "art" mode keeps distinct illustrationIds -> 5 unique artworks
        SearchCriteria uniqueArt = new SearchCriteria();
        uniqueArt.setUniqueMode("art");
        assertEquals(5, collectionService.searchCollection(OWNER_ONE, uniqueArt).size());

        // "prints" mode keeps all printings -> 5 printings
        SearchCriteria uniquePrints = new SearchCriteria();
        uniquePrints.setUniqueMode("prints");
        assertEquals(5, collectionService.searchCollection(OWNER_ONE, uniquePrints).size());
    }

    /**
     * Verifies that {@link CollectionService#searchCollection} filters cards by both positive
     * ({@code restricted:vintage}) and negated ({@code NOT banned:commander}) paired format
     * legality {@link SearchFilterTerm} criteria, returning the expected matching cards for
     * each owner.
     */
    @Test
    void searchCollectionSingleAndNegatedLegalitySuccess() {
        // OWNER_ONE: only Sol Ring is restricted in vintage
        SearchCriteria restrictedVintage = new SearchCriteria();
        restrictedVintage.setLegalityTerms(List.of(
                new SearchFilterTerm("restricted:vintage", false, false)
        ));

        List<Card> vintageRestricted = collectionService.searchCollection(OWNER_ONE, restrictedVintage);
        assertEquals(1, vintageRestricted.size());
        assertEquals("Sol Ring", vintageRestricted.get(0).getCardName());

        // OWNER_TWO: Tinker is banned in commander; NOT banned in commander returns Jace, Omniscience, Welding Jar
        SearchCriteria notBannedCommander = new SearchCriteria();
        notBannedCommander.setLegalityTerms(List.of(
                new SearchFilterTerm("banned:commander", true, false)
        ));

        List<Card> commanderNotBanned = collectionService.searchCollection(OWNER_TWO, notBannedCommander);
        assertEquals(3, commanderNotBanned.size());
        assertEquals("Jace, Wielder of Mysteries", commanderNotBanned.get(0).getCardName());
        assertEquals("Omniscience", commanderNotBanned.get(1).getCardName());
        assertEquals("Welding Jar", commanderNotBanned.get(2).getCardName());
    }

    /**
     * Verifies compound boolean filtering across paired format legality {@link SearchFilterTerm}
     * criteria in {@link CollectionService#searchCollection}, confirming both {@code OR}-joined
     * legality conditions ({@code legal:standard OR restricted:vintage}) and {@code AND}-joined
     * positive/negated legality conditions ({@code legal:commander AND NOT legal:legacy}).
     */
    @Test
    void searchCollectionCompoundAndOrLegalityLogicSuccess() {
        // OWNER_ONE: (IS legal in standard) OR (IS restricted in vintage) -> matches Island + Sol Ring
        SearchCriteria orCriteria = new SearchCriteria();
        orCriteria.setLegalityTerms(List.of(
                new SearchFilterTerm("legal:standard", false, false),
                new SearchFilterTerm("restricted:vintage", false, true)
        ));

        List<Card> standardOrRestricted = collectionService.searchCollection(OWNER_ONE, orCriteria);
        assertEquals(2, standardOrRestricted.size());
        assertEquals("Island", standardOrRestricted.get(0).getCardName());
        assertEquals("Sol Ring", standardOrRestricted.get(1).getCardName());

        // OWNER_ONE: (IS legal in commander) AND (NOT legal in legacy) -> matches only Sol Ring (banned in legacy)
        SearchCriteria andNotCriteria = new SearchCriteria();
        andNotCriteria.setLegalityTerms(List.of(
                new SearchFilterTerm("legal:commander", false, false),
                new SearchFilterTerm("legal:legacy", true, false)
        ));

        List<Card> commanderButNotLegacy = collectionService.searchCollection(OWNER_ONE, andNotCriteria);
        assertEquals(1, commanderButNotLegacy.size());
        assertEquals("Sol Ring", commanderButNotLegacy.get(0).getCardName());
    }

    /**
     * Resets the test database to its clean baseline state by executing {@code cleanDB.sql}
     * after all tests in the class have completed.
     */
    @AfterAll
    static void cleanUp() {
        Database.getInstance().runSQL("cleanDB.sql");
    }
}
