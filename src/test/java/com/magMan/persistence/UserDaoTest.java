package com.magMan.persistence;

import com.magMan.entity.User;
import com.magMan.util.Database;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying {@link GenericDao} CRUD and query operations against the {@link User} entity.
 */
class UserDaoTest {

    GenericDao<User> userDao;

    /**
     * Initializes a fresh {@link GenericDao} instance for {@link User} and resets the test
     * database by executing {@code cleanDB.sql} before each JUnit test.
     */
    @BeforeEach
    void setUp() {
        userDao = new GenericDao<>(User.class);
        Database database = Database.getInstance();
        database.runSQL("cleanDB.sql");
    }

    /**
     * Verifies that {@link GenericDao#getById(int)} retrieves an existing {@link User}
     * record (ID {@code 1}) with its expected Cognito subject, username, and email.
     */
    @Test
    void getByIdSuccess() {
        User retrievedUser = userDao.getById(1);
        assertNotNull(retrievedUser);
        assertEquals(1, retrievedUser.getId());
        assertEquals("test-sub-tim", retrievedUser.getCognitoSub());
        assertEquals("tim", retrievedUser.getUserName());
        assertEquals("thamilton12@madisoncollege.edu", retrievedUser.getEmail());
    }

    /**
     * Verifies that calling {@link GenericDao#getById(int)} with a non-existent primary key
     * ({@code 9999}) returns {@code null}.
     */
    @Test
    void getByIdNonExistentReturnsNull() {
        assertNull(userDao.getById(9999));
    }

    /**
     * Verifies that {@link GenericDao#update(Object)} persists modifications to an existing
     * {@link User} entity in the database and that subsequent retrieval reflects the updated state.
     */
    @Test
    void updateSuccess() {
        User userToUpdate = userDao.getById(2);
        userToUpdate.setEmail("urza.artificer@dominaria.org");
        userDao.update(userToUpdate);

        User actualUser = userDao.getById(2);
        assertEquals("urza.artificer@dominaria.org", actualUser.getEmail());
        assertEquals(userToUpdate, actualUser);
    }

    /**
     * Verifies that {@link GenericDao#insert(Object)} persists a new {@link User} entity
     * to the database, assigns a non-zero generated ID, and allows accurate retrieval of
     * the inserted record.
     */
    @Test
    void insertSuccess() {
        User userToInsert = new User("cognito-sub-4", "jace", "jace@ravnica.org");
        int insertedUserId = userDao.insert(userToInsert);
        assertNotEquals(0, insertedUserId);

        User insertedUser = userDao.getById(insertedUserId);
        assertNotNull(insertedUser);
        assertEquals("cognito-sub-4", insertedUser.getCognitoSub());
        assertEquals("jace", insertedUser.getUserName());
        assertEquals("jace@ravnica.org", insertedUser.getEmail());
        assertEquals(userToInsert, insertedUser);
    }

    /**
     * Verifies that {@link GenericDao#delete(Object)} removes an existing {@link User}
     * record from the database.
     */
    @Test
    void deleteSuccess() {
        User userToDelete = userDao.getById(3);
        assertNotNull(userToDelete);

        userDao.delete(userToDelete);
        assertNull(userDao.getById(3));
    }

    /**
     * Verifies that {@link GenericDao#getAll()} retrieves all 3 seeded {@link User} records
     * from the test database.
     */
    @Test
    void getAllSuccess() {
        List<User> users = userDao.getAll();
        assertEquals(3, users.size());
    }

    /**
     * Verifies that {@link GenericDao#getByPropertyEqual(String, Object)} queries {@link User}
     * entities by an exact property match ({@code cognitoSub}) and returns the expected user.
     */
    @Test
    void getByPropertyEqualSuccess() {
        User expectedUser = userDao.getById(2);
        List<User> users = userDao.getByPropertyEqual("cognitoSub", "test-owner-1");
        assertEquals(1, users.size());
        assertEquals(expectedUser, users.get(0));
    }

    /**
     * Verifies that {@link GenericDao#getByPropertyLike(String, Object)} queries {@link User}
     * entities using a substring match ({@code email}) and returns all matching users.
     */
    @Test
    void getByPropertyLikeSuccess() {
        List<User> users = userDao.getByPropertyLike("email", "planeswalker.com");
        assertEquals(2, users.size());
    }

    /**
     * Verifies that {@link GenericDao#getByPropertiesEqual(Map)} queries {@link User} entities
     * using multiple exact property criteria ({@code userName} and {@code email}).
     */
    @Test
    void getByPropertiesEqualSuccess() {
        User expectedUser = userDao.getById(3);
        List<User> users = userDao.getByPropertiesEqual(
                Map.of(
                        "userName", "mishra",
                        "email", "mishra@planeswalker.com"
                )
        );
        assertEquals(1, users.size());
        assertEquals(expectedUser, users.get(0));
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
