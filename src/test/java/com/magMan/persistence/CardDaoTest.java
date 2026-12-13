package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.entity.Ruling;
import com.magMan.entity.User;
import com.magMan.scryfall.SearchFilterTerm;
import com.magMan.util.Database;
import jakarta.persistence.criteria.Predicate;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CardDaoTest {

    GenericDao<Card> cardDao;
    GenericDao<Ruling> rulingDao;
    GenericDao<User> userDao;

    /**
     * Initializes fresh {@link GenericDao} instances for {@link Card} and {@link Ruling}
     * and resets the test database by executing {@code cleanDB.sql} before each JUnit test.
     */
    @BeforeEach
    void setUp() {
        cardDao = new GenericDao<>(Card.class);
        rulingDao = new GenericDao<>(Ruling.class);
        userDao = new GenericDao<>(User.class);
        Database database = Database.getInstance();
        database.runSQL("cleanDB.sql");
    }

    /**
     * Verifies that {@link GenericDao#getById(int)} retrieves an existing {@link Card}
     * record (ID {@code 1}) with its expected name, converted mana cost, and type.
     */
    @Test
    void getByIdSuccess() {
        Card retrievedCard = cardDao.getById(1);
        assertNotNull(retrievedCard);
        assertEquals(1, retrievedCard.getId());
        assertEquals("Counterspell", retrievedCard.getCardName());
        assertEquals(2, (int) retrievedCard.getCardCmc());
        assertEquals("Instant", retrievedCard.getCardType());
    }

    /**
     * Verifies that {@link GenericDao#update(Object)} persists modifications to an existing
     * {@link Card} entity in the database and that subsequent retrieval reflects the updated state.
     */
    @Test
    void updateSuccess() {
        Card cardToUpdate = cardDao.getById(1);
        cardToUpdate.setCardName("FakeCardName");
        cardDao.update(cardToUpdate);

        Card actualCard = cardDao.getById(1);
        assertEquals(cardToUpdate, actualCard);
    }

    /**
     * Verifies that {@link GenericDao#insert(Object)} persists a new {@link Card} entity
     * to the database, assigns a non-zero generated ID, and allows accurate retrieval of
     * the inserted record.
     */
    @Test
    void insertSuccess() {
        User owner = userDao.getById(2);
        Card cardToInsert = new Card("Static Orb", 3, "Artifact", 1);
        cardToInsert.setScryfallUuid("FakeScryfallUuid");
        cardToInsert.setUser(owner);
        int insertedCardId = cardDao.insert(cardToInsert);
        assertNotEquals(0, insertedCardId);
        Card insertedCard = cardDao.getById(insertedCardId);
        assertEquals("Static Orb", insertedCard.getCardName());
        assertEquals(owner, insertedCard.getUser());
        assertEquals(cardToInsert, insertedCard);
    }

    /**
     * Verifies that deleting a {@link Card} via {@link GenericDao#delete(Object)} removes
     * the card record and cascades deletion to all associated {@link Ruling} entities.
     */
    @Test
    void deleteWithRulingsSuccess() {
        Card urzaLordHighArtificer = cardDao.getById(3);
        List<Ruling> rulings = urzaLordHighArtificer.getRulings();

        ArrayList<Number> rulingsIdNumbers = new ArrayList<>();
        for (Ruling ruling : rulings) {
            int rulingId = ruling.getId();
            rulingsIdNumbers.add(rulingId);
        }

        cardDao.delete(urzaLordHighArtificer);

        assertNull(cardDao.getById(3));

        for (Number currentRulingId : rulingsIdNumbers) {
            assertNull(rulingDao.getById((int) currentRulingId));
        }
    }

    /**
     * Verifies that {@link GenericDao#getAll()} retrieves all seeded {@link Card} records
     * from the test database and that every persisted card is present in the returned list.
     */
    @Test
    void getAllSuccess() {
        List<Card> cards = cardDao.getAll();
        assertEquals(8, cards.size());

        for (int i = 1; i <= cards.size(); i++) {
            Card card = cardDao.getById(i);
            assertTrue(cards.contains(card));
        }
    }

    /**
     * Verifies that {@link GenericDao#getByPropertyEqual(String, Object)} queries {@link Card}
     * entities by an exact property match ({@code cardName}) and returns the expected matching record.
     */
    @Test
    void getByPropertyEqualSuccess() {
        Card jaceWielderOfMysteries = cardDao.getById(7);
        List<Card> cards = cardDao.getByPropertyEqual("cardName", "Jace, Wielder of Mysteries");
        assertEquals(1, cards.size());
        assertEquals(jaceWielderOfMysteries, cards.get(0));
    }

    /**
     * Verifies that {@link GenericDao#getByPropertyLike(String, Object)} queries {@link Card}
     * entities using a substring match ({@code cardName} containing {@code "in"}) and returns
     * all expected matching records.
     */
    @Test
    void getByPropertyLikeSuccess() {
        Card solRing = cardDao.getById(2);
        Card tinker = cardDao.getById(5);
        Card weldingJar = cardDao.getById(8);
        List<Card> cards = cardDao.getByPropertyLike("cardName", "in");
        assertEquals(3, cards.size());
        assertTrue(cards.containsAll(List.of(solRing, tinker, weldingJar)));
    }

    /**
     * Verifies that {@link GenericDao#getByPropertiesEqual} queries {@link Card} entities
     * using multiple exact property criteria ({@code ownerId} and {@code scryfallUuid}) and
     * returns the single expected matching record.
     */
    @Test
    void getByPropertiesEqualSuccess() {
        Card counterspell = cardDao.getById(1);
        List<Card> cards = cardDao.getByPropertiesEqual(
                Map.of(
                        "user", counterspell.getUser(),
                        "scryfallUuid", counterspell.getScryfallUuid()
                )
        );
        assertEquals(1, cards.size());
        assertEquals(counterspell, cards.get(0));
    }

    /**
     * Verifies that {@link GenericDao#getByPropertiesEqualAndLike} queries {@link Card}
     * entities by combining exact property matches ({@code ownerId} and {@code scryfallUuid})
     * with a substring match ({@code cardName} containing {@code "in"}) and returns the
     * single expected matching record.
     */
    @Test
    void getByPropertiesEqualAndLikeSuccess() {
        Card solRing = cardDao.getById(2);
        List<Card> cards = cardDao.getByPropertiesEqualAndLike(
                Map.of(
                        "user", solRing.getUser(),
                        "scryfallUuid", solRing.getScryfallUuid()
                ),
                Map.of("cardName", "in")
        );
        assertEquals(1, cards.size());
        assertEquals(solRing, cards.get(0));
    }

    /**
     * Verifies user collection isolation in {@link GenericDao#getByPropertiesEqual} by
     * confirming that querying for a {@link Card} using its {@code scryfallUuid} paired with
     * a different {@code ownerId} returns no results.
     */
    @Test
    void getByPropertiesEqualCrossUserIsolationSuccess() {
        Card counterspell = cardDao.getById(1);
        User mishra = userDao.getById(3);
        List<Card> otherUserCards = cardDao.getByPropertiesEqual(
                Map.of(
                        "user", mishra,
                        "scryfallUuid", counterspell.getScryfallUuid()
                )
        );
        assertTrue(otherUserCards.isEmpty());
    }

    /**
     * Verifies that inserting a {@link Card} with a populated format {@code legalities} map
     * via {@link GenericDao#insert} persists the {@code card_legalities} element collection
     * and accurately restores all four format legality mappings ({@code commander},
     * {@code modern}, {@code standard}, and {@code vintage}) upon retrieval.
     */
    @Test
    void insertAndRetrieveWithLegalitiesSuccess() {
        Card cardToInsert = new Card("Lightning Bolt", 1, "Instant", 4);
        cardToInsert.setScryfallUuid("bolt-test-uuid");
        cardToInsert.setUser(userDao.getById(2));
        cardToInsert.setLegalities(Map.of(
                "commander", "legal",
                "modern", "legal",
                "standard", "not_legal",
                "vintage", "legal"
        ));

        int insertedId = cardDao.insert(cardToInsert);
        assertNotEquals(0, insertedId);

        Card retrievedCard = cardDao.getById(insertedId);
        assertNotNull(retrievedCard);
        assertEquals(4, retrievedCard.getLegalities().size());
        assertEquals("legal", retrievedCard.getLegalities().get("commander"));
        assertEquals("legal", retrievedCard.getLegalities().get("modern"));
        assertEquals("not_legal", retrievedCard.getLegalities().get("standard"));
        assertEquals("legal", retrievedCard.getLegalities().get("vintage"));
    }

    /**
     * Verifies that modifying an existing {@link Card}'s {@code legalities} map (updating
     * a format status and removing another) and calling {@link GenericDao#update} persists
     * the changes to the {@code card_legalities} element collection in the database.
     */
    @Test
    void updateLegalitiesSuccess() {
        Card tinker = cardDao.getById(5);
        assertEquals("banned", tinker.getLegalities().get("commander"));

        tinker.getLegalities().put("commander", "legal");
        tinker.getLegalities().remove("oldschool");
        cardDao.update(tinker);

        Card updatedTinker = cardDao.getById(5);
        assertEquals("legal", updatedTinker.getLegalities().get("commander"));
        assertFalse(updatedTinker.getLegalities().containsKey("oldschool"));
    }

    /**
     * Verifies that inserting a new {@link Card} with an attached {@link Ruling} via
     * {@link GenericDao#insert} cascades persistence to the {@code rulings} table,
     * assigns a non-zero ruling ID, and restores the ruling upon card retrieval.
     */
    @Test
    void insertWithRulingsCascadeSuccess() {
        Card cardWithRuling = new Card("Blood Moon", 3, "Enchantment", 1);
        cardWithRuling.setScryfallUuid("blood-moon-uuid");
        cardWithRuling.setUser(userDao.getById(2));

        LocalDate expectedDate = LocalDate.of(2020, 8, 7);
        Ruling ruling = new Ruling(
                expectedDate,
                "Nonbasic lands will lose any other land types and abilities they had.",
                cardWithRuling
        );
        cardWithRuling.addRuling(ruling);

        int insertedId = cardDao.insert(cardWithRuling);
        Card retrievedCard = cardDao.getById(insertedId);

        assertNotNull(retrievedCard);
        assertEquals(1, retrievedCard.getRulings().size());
        assertEquals(expectedDate, retrievedCard.getRulings().get(0).getRulingDate());
        assertNotEquals(0, retrievedCard.getRulings().get(0).getId());
    }

    /**
     * Verifies that calling {@link GenericDao#getById} with a non-existent primary key
     * ({@code 9999}) returns {@code null}.
     */
    @Test
    void getByIdNonExistentReturnsNull() {
        assertNull(cardDao.getById(9999));
    }

    /**
     * Verifies that {@link GenericDao#findByCriteria} filters {@link Card} entities using
     * a custom {@link GenericDao.CriteriaSpecification} and sorts the matching results in
     * descending order by the specified field.
     */
    @Test
    void findByCriteriaWithSortingSuccess() {
        List<Card> cards = cardDao.findByCriteria(
                (builder, query, root) -> List.of(
                        builder.equal(root.get("user").get("cognitoSub"), "test-owner-1")
                ),
                "cardName",
                true
        );

        assertEquals(4, cards.size());
        assertEquals("Urza, Lord High Artificer", cards.get(0).getCardName());
        assertEquals("Sol Ring", cards.get(1).getCardName());
        assertEquals("Island", cards.get(2).getCardName());
        assertEquals("Counterspell", cards.get(3).getCardName());
    }

    /**
     * Verifies that {@link GenericDao#findPaginated} performs ungrouped server-side pagination
     * when {@code groupBuilder} is {@code null}, accurately reporting {@code totalCount},
     * slicing consecutive pages by {@code offset} and {@code limit}, and returning an empty
     * item list when {@code offset} exceeds {@code totalCount}.
     */
    @Test
    void findPaginatedUngroupedSuccess() {
        GenericDao.CriteriaSpecification<Card> ownerSpec = (builder, query, root) ->
                List.of(builder.equal(root.get("user").get("cognitoSub"), "test-owner-1"));

        PaginatedResult<Card> page1 = cardDao.findPaginated(ownerSpec, null, 0, 2, "cardName", false);
        assertEquals(4L, page1.getTotalCount());
        assertEquals(2, page1.getItems().size());
        assertEquals("Counterspell", page1.getItems().get(0).getCardName());
        assertEquals("Island", page1.getItems().get(1).getCardName());

        PaginatedResult<Card> page2 = cardDao.findPaginated(ownerSpec, null, 2, 2, "cardName", false);
        assertEquals(4L, page2.getTotalCount());
        assertEquals(2, page2.getItems().size());
        assertEquals("Sol Ring", page2.getItems().get(0).getCardName());
        assertEquals("Urza, Lord High Artificer", page2.getItems().get(1).getCardName());

        PaginatedResult<Card> outOfBounds = cardDao.findPaginated(ownerSpec, null, 10, 2, "cardName", false);
        assertEquals(4L, outOfBounds.getTotalCount());
        assertTrue(outOfBounds.getItems().isEmpty());
    }

    /**
     * Verifies that {@link GenericDao#findPaginated} performs SQL-grouped deduplicated
     * pagination when a {@link GenericDao.GroupExpressionBuilder} is supplied, collapsing
     * duplicate printings sharing the same {@code scryfallOracleId} into a single group
     * in both {@code totalCount} and the returned page slice.
     */
    @Test
    void findPaginatedGroupedDeduplicationSuccess() {
        // Insert a second printing of Counterspell sharing the same scryfallOracleId
        Card duplicatePrinting = new Card("Counterspell", 2, "Instant", 1);
        duplicatePrinting.setUser(userDao.getById(2));
        duplicatePrinting.setScryfallUuid("duplicate-counterspell-uuid");
        duplicatePrinting.setScryfallOracleId("cc187110-1148-4090-bbb8-e205694a39f5");
        cardDao.insert(duplicatePrinting);

        GenericDao.CriteriaSpecification<Card> ownerSpec = (builder, query, root) ->
                List.of(builder.equal(root.get("user").get("cognitoSub"), "test-owner-1"));
        GenericDao.GroupExpressionBuilder<Card> oracleGroup = (builder, root) ->
                builder.coalesce(builder.nullif(root.get("scryfallOracleId"), ""), builder.lower(root.get("cardName")));

        PaginatedResult<Card> result = cardDao.findPaginated(ownerSpec, oracleGroup, 0, 10, "cardName", false);

        // 5 total rows exist for test-owner-1, but only 4 distinct Oracle cards
        assertEquals(4L, result.getTotalCount());
        assertEquals(4, result.getItems().size());
        assertEquals("Counterspell", result.getItems().get(0).getCardName());
        assertEquals("Island", result.getItems().get(1).getCardName());
        assertEquals("Sol Ring", result.getItems().get(2).getCardName());
        assertEquals("Urza, Lord High Artificer", result.getItems().get(3).getCardName());
    }

    /**
     * Verifies that {@link GenericDao#buildFilterTermPredicates} constructs case-insensitive
     * {@code AND}/{@code OR} grouped and negated predicates for {@link com.magMan.scryfall.SearchFilterTerm}
     * lists when executed through {@link GenericDao#findByCriteria}.
     */
    @Test
    void buildFilterTermPredicatesAndOrNegationSuccess() {
        List<SearchFilterTerm> rarityTerms = List.of(
                new SearchFilterTerm("mythic", false, false),
                new SearchFilterTerm("rare", false, true)
        );

        List<Card> rareOrMythic = cardDao.findByCriteria(
                (builder, query, root) -> {
                    List<Predicate> preds = new ArrayList<>();
                    preds.add(builder.equal(root.get("user").get("cognitoSub"), "test-owner-2"));
                    preds.addAll(cardDao.buildFilterTermPredicates(builder, root, "cardRarity", rarityTerms, false));
                    return preds;
                },
                "cardName",
                false
        );

        assertEquals(2, rareOrMythic.size());
        assertEquals("Jace, Wielder of Mysteries", rareOrMythic.get(0).getCardName());
        assertEquals("Omniscience", rareOrMythic.get(1).getCardName());
    }

    /**
     * Resets the test database to its clean baseline state by executing {@code cleanDB.sql}
     * after all tests in the class have completed.
     */
    @AfterAll
    static void cleanUp() {
        Database database = Database.getInstance();
        database.runSQL("cleanDB.sql");
    }
}