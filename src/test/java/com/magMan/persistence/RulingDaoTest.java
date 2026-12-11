package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.entity.Ruling;
import com.magMan.util.Database;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RulingDaoTest {

    GenericDao<Card> cardDao;
    GenericDao<Ruling> rulingDao;

    /**
     * Initializes fresh {@link GenericDao} instances for {@link Card} and {@link Ruling}
     * and resets the test database by executing {@code cleanDB.sql} before each JUnit test.
     */
    @BeforeEach
    void setUp() {
        cardDao = new GenericDao<>(Card.class);
        rulingDao = new GenericDao<>(Ruling.class);
        Database database = Database.getInstance();
        database.runSQL("cleanDB.sql");
    }

    /**
     * Verifies that {@link GenericDao#getById} retrieves an existing {@link Ruling}
     * record (ID {@code 1}) with its expected text, date, and associated parent {@link Card}.
     */
    @Test
    void getByIdSuccess() {
        Ruling retrievedRuling = rulingDao.getById(1);
        Card urzaLordHighArtificer = cardDao.getById(3);
        assertNotNull(retrievedRuling);
        assertEquals("If a spell has X in its mana cost, you must choose 0 as the value of X when casting it without paying its mana cost.", retrievedRuling.getRulingText());
        assertEquals(LocalDate.parse("2022-12-08"), retrievedRuling.getRulingDate());
        assertEquals(urzaLordHighArtificer, retrievedRuling.getCard());
    }

    /**
     * Verifies that {@link GenericDao#update} persists modifications to an existing
     * {@link Ruling} entity in the database and that subsequent retrieval reflects the updated date.
     */
    @Test
    void updateSuccess() {
        Ruling ruling = rulingDao.getById(2);
        ruling.setRulingDate(LocalDate.parse("9999-12-31"));
        rulingDao.update(ruling);

        Ruling updatedRuling = rulingDao.getById(2);
        assertEquals(ruling, updatedRuling);
    }

    /**
     * Verifies that {@link GenericDao#insert} persists a new {@link Ruling} entity
     * associated with an existing {@link Card} and that subsequent retrieval matches
     * the inserted ruling and its parent card.
     */
    @Test
    void insertSuccess() {
        Card counterspell = cardDao.getById(1);
        Ruling fakeRuling = new Ruling(LocalDate.parse("2999-12-31"), "This ruling is a fake!", counterspell);
        int insertedFakeRulingId = rulingDao.insert(fakeRuling);
        Ruling retrievedFakeRuling = rulingDao.getById(insertedFakeRulingId);

        assertNotNull(retrievedFakeRuling);
        assertEquals(fakeRuling, retrievedFakeRuling);
        assertEquals(fakeRuling.getCard(), retrievedFakeRuling.getCard());
    }

    /**
     * Verifies that {@link GenericDao#delete} removes an existing {@link Ruling} record
     * (ID {@code 6}) from the database so subsequent lookups return {@code null}.
     */
    @Test
    void deleteSuccess() {
        rulingDao.delete(rulingDao.getById(6));
        assertNull(rulingDao.getById(6));
    }

    /**
     * Verifies that {@link GenericDao#getAll} retrieves all seeded {@link Ruling} records
     * from the test database and that every persisted ruling is present in the returned list.
     */
    @Test
    void getAllSuccess() {
        List<Ruling> rulings = rulingDao.getAll();
        assertEquals(6, rulings.size());

        for (int i = 1; i <= rulings.size(); i++) {
            Ruling ruling = rulingDao.getById(i);
            assertTrue(rulings.contains(ruling));
        }
    }

    /**
     * Verifies that {@link GenericDao#getByPropertyEqual} queries {@link Ruling} entities
     * by an exact property match ({@code rulingDate} equal to {@code 2018-07-13}) and returns
     * all expected matching records.
     */
    @Test
    void getByPropertyEqualSuccess() {
        Ruling expectedRuling1 = rulingDao.getById(3);
        Ruling expectedRuling2 = rulingDao.getById(6);
        List<Ruling> rulings = rulingDao.getByPropertyEqual("rulingDate", LocalDate.parse("2018-07-13"));
        assertEquals(2, rulings.size());
        assertTrue(rulings.containsAll(List.of(expectedRuling1, expectedRuling2)));
    }

    /**
     * Verifies that {@link GenericDao#getByPropertyLike} queries {@link Ruling} entities
     * using a substring match ({@code rulingText} containing {@code "abilities"}) and returns
     * all expected matching records.
     */
    @Test
    void getByPropertyLike() {
        Ruling expectedRuling1 = rulingDao.getById(5);
        Ruling expectedRuling2 = rulingDao.getById(6);
        List<Ruling> rulings = rulingDao.getByPropertyLike("rulingText", "abilities");
        assertEquals(2, rulings.size());
        assertTrue(rulings.containsAll(List.of(expectedRuling1, expectedRuling2)));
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