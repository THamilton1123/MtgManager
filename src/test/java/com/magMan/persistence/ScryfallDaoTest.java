package com.magMan.persistence;

import com.fasterxml.jackson.databind.JsonNode;
import com.magMan.scryfall.SearchCriteria;
import com.magMan.scryfall.SearchFilterTerm;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScryfallDaoTest {

    private static final ScryfallDao dao = new ScryfallDao();

    // =========================================================================
    // 1. OFFLINE UNIT TESTS (Instant, 0 API requests, tests query permutations)
    // =========================================================================

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} returns an empty string when
     * provided with either {@code null} or an empty {@link SearchCriteria} instance.
     */
    @Test
    void buildQueryString_nullOrEmptyCriteriaReturnsEmptyString() {
        assertEquals("", dao.buildQueryString(null));
        assertEquals("", dao.buildQueryString(new SearchCriteria()));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats an exact-name search
     * criterion into Scryfall's quoted exact-match syntax ({@code !"Propaganda" not:digital}).
     */
    @Test
    void buildQueryString_exactName() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("Propaganda");
        criteria.setExactName(true);

        assertEquals("!\"Propaganda\" not:digital", dao.buildQueryString(criteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats a partial card name alongside
     * Oracle rules text containing embedded double quotes, escaping internal quotes into valid
     * Scryfall query syntax ({@code Urza fo:"Draw \"two\" cards" not:digital}).
     */
    @Test
    void buildQueryString_partialNameAndEscapedQuotes() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("Urza");
        criteria.setExactName(false);
        criteria.setOracleText("Draw \"two\" cards");

        assertEquals("Urza fo:\"Draw \\\"two\\\" cards\" not:digital", dao.buildQueryString(criteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats supertype, card type,
     * subtype, and numeric card statistic comparisons ({@code cmc<=}, {@code pow>=},
     * {@code tou=}, and {@code loy>}) into the expected Scryfall query syntax.
     */
    @Test
    void buildQueryString_typesAndNumericOperators() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setSuperTypeTerms(List.of(new SearchFilterTerm("Legendary", false, false)));
        criteria.setCardTypeTerms(List.of(new SearchFilterTerm("Creature", false, false)));
        criteria.setSubTypeTerms(List.of(
                new SearchFilterTerm("Human", false, false),
                new SearchFilterTerm("Wizard", false, false)
        ));
        criteria.setCmcOperator("<=");
        criteria.setCmc(4);
        criteria.setPowerOperator(">=");
        criteria.setPower("2");
        criteria.setToughnessOperator("=");
        criteria.setToughness("3");
        criteria.setLoyaltyOperator(">");
        criteria.setLoyalty("3");

        String expected = "t:legendary t:creature t:human t:wizard cmc<=4 pow>=2 tou=3 loy>3 not:digital";
        assertEquals(expected, dao.buildQueryString(criteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats negated types ({@code -t:artifact}),
     * parenthesized {@code OR}-joined subtype groups ({@code (t:human OR t:elf)}), and quoted
     * multi-word subtypes ({@code -t:"time lord"}) into valid Scryfall query syntax.
     */
    @Test
    void buildQueryString_gathererTypeNegationOrGroupingAndMultiWord() {
        SearchCriteria criteria = new SearchCriteria();
        // (t:human OR t:elf) AND -t:"time lord"
        criteria.setSubTypeTerms(List.of(
                new SearchFilterTerm("Human", false, false),
                new SearchFilterTerm("Elf", false, true),
                new SearchFilterTerm("Time Lord", true, false)
        ));
        // -t:artifact
        criteria.setCardTypeTerms(List.of(
                new SearchFilterTerm("Artifact", true, false)
        ));

        String expected = "-t:artifact (t:human OR t:elf) -t:\"time lord\" not:digital";
        assertEquals(expected, dao.buildQueryString(criteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats color search modes
     * ({@code c=} for {@code "Exactly"} and {@code -c:} for {@code "Exclude"}) alongside
     * mana cost filters ({@code m:} and {@code -has:manacost}) into valid Scryfall query syntax.
     */
    @Test
    void buildQueryString_colorModesAndManaCost() {
        // Exact colors + mana cost
        SearchCriteria exactCriteria = new SearchCriteria();
        exactCriteria.setColors(List.of("u", "r"));
        exactCriteria.setColorSearchType("Exactly");
        exactCriteria.setManaCost("{1}{U}{R}");

        assertEquals("m:{1}{U}{R} c=UR not:digital", dao.buildQueryString(exactCriteria));

        // Exclude colors + no mana cost
        SearchCriteria excludeCriteria = new SearchCriteria();
        excludeCriteria.setColors(List.of("B", "G"));
        excludeCriteria.setColorSearchType("Exclude");
        excludeCriteria.setNoManaCost(true);

        assertEquals("-has:manacost -c:BG not:digital", dao.buildQueryString(excludeCriteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} translates color identity search
     * modes ({@code identity=} for {@code "Exactly"} and {@code identity<=} for {@code "Within"})
     * into valid Scryfall query syntax.
     */
    @Test
    void buildQueryString_colorIdentityModes() {
        SearchCriteria exactIdentity = new SearchCriteria();
        exactIdentity.setName("Kenrith");
        exactIdentity.setColorIdentity(List.of("W", "U", "B", "R", "G"));
        exactIdentity.setColorIdentitySearchType("Exactly");

        assertEquals("Kenrith identity=WUBRG not:digital", dao.buildQueryString(exactIdentity));

        SearchCriteria withinIdentity = new SearchCriteria();
        withinIdentity.setColorIdentity(List.of("W", "U"));
        withinIdentity.setColorIdentitySearchType("Within");

        assertEquals("identity<=WU not:digital", dao.buildQueryString(withinIdentity));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats combined set code, rarity,
     * flavor text, artist name, language, and format legality ({@code not_legal:commander} to
     * {@code -legal:commander}) criteria into valid Scryfall query syntax.
     */
    @Test
    void buildQueryString_formatLegalitySetRarityFlavorArtistLanguage() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setLegalityTerms(List.of(
                new SearchFilterTerm("not_legal:commander", false, false)
        ));
        criteria.setSetCodeTerms(List.of(
                new SearchFilterTerm("lea", false, false),
                new SearchFilterTerm("bro", false, true)
        ));
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("Rare", false, false),
                new SearchFilterTerm("Mythic", false, true)
        ));
        criteria.setFlavorText("In the beginning");
        criteria.setArtistName("Christopher Rush");
        criteria.setLanguage("en");

        String expected = "(s:lea OR s:bro) (r:rare OR r:mythic) ft:\"In the beginning\" a:\"Christopher Rush\" lang:en " +
                "-legal:commander not:digital";
        assertEquals(expected, dao.buildQueryString(criteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} formats negated set code
     * ({@code -s:sld}) and negated rarity ({@code -r:common -r:uncommon}) criteria into
     * valid Scryfall query syntax.
     */
    @Test
    void buildQueryString_negatedSetAndRarity() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setSetCodeTerms(List.of(
                new SearchFilterTerm("sld", true, false)
        ));
        criteria.setRarityTerms(List.of(
                new SearchFilterTerm("Common", true, false),
                new SearchFilterTerm("Uncommon", true, false)
        ));

        String expected = "-s:sld -r:common -r:uncommon not:digital";
        assertEquals(expected, dao.buildQueryString(criteria));
    }

    /**
     * Verifies that {@link ScryfallDao#buildQueryString} translates compound {@code AND}/{@code OR}
     * format legality criteria—including {@code OR}-grouped clauses and double-negated
     * {@code not_legal} terms—into valid Scryfall query syntax.
     */
    @Test
    void buildQueryString_compoundLegalityAndOrNotLogic() {
        SearchCriteria criteria = new SearchCriteria();
        // (legal:commander OR -banned:commander) AND restricted:vintage AND legal:standard
        criteria.setLegalityTerms(List.of(
                new SearchFilterTerm("legal:commander", false, false),
                new SearchFilterTerm("banned:commander", true, true),
                new SearchFilterTerm("restricted:vintage", false, false),
                new SearchFilterTerm("not_legal:standard", true, false)
        ));

        String expected = "(legal:commander OR -banned:commander) restricted:vintage legal:standard not:digital";
        assertEquals(expected, dao.buildQueryString(criteria));
    }

    // =========================================================================
    // 2. LIVE API TESTS (Rate-limited automatically at >= 550ms per request)
    // =========================================================================

    /**
     * Verifies that {@link ScryfallDao#searchScryfall} queries Scryfall's live API for an
     * exact card name ({@code "Propaganda"}) with {@code uniqueMode} set to {@code "prints"}
     * and returns a non-empty JSON array containing multiple distinct printings.
     */
    @Test
    void searchScryfall_exactNameAllPrintingsReturnsMultiplePrintings() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("Propaganda");
        criteria.setExactName(true);
        criteria.setUniqueMode("prints");

        JsonNode results = dao.searchScryfall(criteria);

        assertNotNull(results, "Expected non-null JsonNode array from Scryfall");
        assertTrue(results.isArray());
        assertTrue(results.size() >= 20, "Expected at least 20 printings of Propaganda, got: " + results.size());
        assertEquals("Propaganda", results.get(0).path("name").asText());
    }

    /**
     * Verifies that {@link ScryfallDao#searchScryfall} queries Scryfall's live API for an
     * exact card name ({@code "Propaganda"}) with {@code uniqueMode} set to {@code "cards"}
     * and collapses all printings into a single card result.
     */
    @Test
    void searchScryfall_uniqueCardsCollapsesPrintingsToOne() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("Propaganda");
        criteria.setExactName(true);
        criteria.setUniqueMode("cards"); // unique=cards

        JsonNode results = dao.searchScryfall(criteria);

        assertNotNull(results);
        assertEquals(1, results.size(), "Expected unique=cards to return exactly 1 card");
    }

    /**
     * Verifies that {@link ScryfallDao#searchScryfall} properly encodes curly braces in
     * mana cost strings (such as {@code "{2}{U}"}) without triggering a JAX-RS URI template
     * exception and retrieves the expected matching card from Scryfall.
     */
    @Test
    void searchScryfall_manaCostWithCurlyBracesDoesNotThrowUriException() {
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("Propaganda");
        criteria.setManaCost("{2}{U}");
        criteria.setUniqueMode("cards");

        JsonNode results = dao.searchScryfall(criteria);

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("Propaganda", results.get(0).path("name").asText());
    }

    /**
     * Verifies that {@link ScryfallDao#getPrintingByUuid} queries Scryfall's live
     * {@code /cards/{id}} endpoint using a verified card UUID and returns a single-element
     * JSON array containing the matching card object.
     */
    @Test
    void getPrintingByUuid_returnsSingleCardArray() {
        // Grab a verified real UUID from a live Propaganda search
        SearchCriteria criteria = new SearchCriteria();
        criteria.setName("Propaganda");
        criteria.setExactName(true);
        criteria.setUniqueMode("cards");

        JsonNode searchResults = dao.searchScryfall(criteria);
        assertNotNull(searchResults);
        String realUuid = searchResults.get(0).path("id").asText();

        // Now verify getPrintingByUuid retrieves that exact card
        JsonNode results = dao.getPrintingByUuid(realUuid);

        assertNotNull(results);
        assertTrue(results.isArray());
        assertEquals(1, results.size());
        assertEquals("Propaganda", results.get(0).path("name").asText());
    }

    /**
     * Verifies that {@link ScryfallDao#searchScryfall} immediately returns {@code null}
     * without making an outbound Scryfall API request when given an empty {@link SearchCriteria}.
     */
    @Test
    void searchScryfall_emptyCriteriaReturnsNullWithoutCallingApi() {
        JsonNode results = dao.searchScryfall(new SearchCriteria());
        assertNull(results);
    }

    /**
     * Verifies that {@link ScryfallDao#getAllFormats} retrieves the live format list from
     * Scryfall and maps raw format keys (such as {@code "commander"}, {@code "paupercommander"},
     * {@code "standardbrawl"}, and {@code "predh"}) to their expected human-readable display labels.
     */
    @Test
    void getAllFormats_returnsDynamicallyFormattedLiveFormats() {
        var formats = dao.getAllFormats();

        assertNotNull(formats);
        assertFalse(formats.isEmpty(), "Expected live formats map from Scryfall");
        assertEquals("Commander", formats.get("commander"));
        assertEquals("Pauper Commander", formats.get("paupercommander"));
        assertEquals("Standard Brawl", formats.get("standardbrawl"));
        assertEquals("PreDH", formats.get("predh"));
    }
}
