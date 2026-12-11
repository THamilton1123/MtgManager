package com.magMan.scryfall;

import org.junit.jupiter.api.Test;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScryfallSearchCriteriaTest {

    /**
     * Creates a lightweight dynamic {@link Proxy} implementation of {@link HttpServletRequest}
     * backed by the provided parameter map, stubbing {@code getParameter} and
     * {@code getParameterValues} for unit testing servlet parameter extraction.
     *
     * @param paramMap a map of HTTP request parameter names to their corresponding value arrays
     * @return a mock {@link HttpServletRequest} proxy instance returning values from {@code paramMap}
     */
    private HttpServletRequest createMockRequest(Map<String, String[]> paramMap) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> {
                    String methodName = method.getName();
                    if ("getParameter".equals(methodName) && args != null && args.length == 1) {
                        String[] values = paramMap.get((String) args[0]);
                        return (values != null && values.length > 0) ? values[0] : null;
                    }
                    if ("getParameterValues".equals(methodName) && args != null && args.length == 1) {
                        return paramMap.get((String) args[0]);
                    }
                    return null;
                }
        );
    }

    /**
     * Verifies that {@link SearchCriteria#buildCriteriaFromRequest} initializes default
     * field values—such as {@code null} text filters, empty filter term lists,
     * {@code "cards"} unique mode, and {@code false} inclusion flags—when given an
     * HTTP request with no parameters.
     */
    @Test
    void buildCriteriaFromRequest_emptyRequestDefaults() {
        HttpServletRequest req = createMockRequest(Map.of());
        SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);

        assertNull(criteria.getName());
        assertFalse(criteria.isExactName());
        assertTrue(criteria.getSetCodeTerms().isEmpty());
        assertTrue(criteria.getRarityTerms().isEmpty());
        assertNull(criteria.getOracleText());
        assertTrue(criteria.getSuperTypeTerms().isEmpty());
        assertTrue(criteria.getCardTypeTerms().isEmpty());
        assertTrue(criteria.getSubTypeTerms().isEmpty());
        assertEquals("cards", criteria.getUniqueMode());
        assertFalse(criteria.isIncludeExtras());
        assertFalse(criteria.isIncludeVariations());
        assertFalse(criteria.isIncludeMultilingual());
        assertTrue(criteria.getLegalityTerms().isEmpty());
    }

    /**
     * Verifies that {@link SearchCriteria#buildCriteriaFromRequest} accurately parses
     * parallel HTTP request parameter arrays for set codes ({@code setCode}, {@code setCodeNegated},
     * {@code setCodeJoin}) and rarities ({@code rarity}, {@code rarityNegated}, {@code rarityJoin})
     * into ordered lists of {@link SearchFilterTerm} objects.
     */
    @Test
    void buildCriteriaFromRequest_parsesSetAndRarityFilterTerms() {
        Map<String, String[]> params = new HashMap<>();
        params.put("setCode", new String[]{"lea", "bro"});
        params.put("setCodeNegated", new String[]{"false", "true"});
        params.put("setCodeJoin", new String[]{"AND", "AND"});

        params.put("rarity", new String[]{"Rare", "Mythic"});
        params.put("rarityNegated", new String[]{"false", "false"});
        params.put("rarityJoin", new String[]{"AND", "OR"});

        HttpServletRequest req = createMockRequest(params);
        SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);

        List<SearchFilterTerm> sets = criteria.getSetCodeTerms();
        assertEquals(2, sets.size());
        assertEquals("lea", sets.get(0).getValue());
        assertFalse(sets.get(0).isNegated());
        assertEquals("bro", sets.get(1).getValue());
        assertTrue(sets.get(1).isNegated());
        assertFalse(sets.get(1).isJoinWithOr());

        List<SearchFilterTerm> rarities = criteria.getRarityTerms();
        assertEquals(2, rarities.size());
        assertEquals("Rare", rarities.get(0).getValue());
        assertEquals("Mythic", rarities.get(1).getValue());
        assertTrue(rarities.get(1).isJoinWithOr());
    }

    /**
     * Verifies that {@link SearchCriteria#buildCriteriaFromRequest} accurately parses
     * parallel HTTP request parameter arrays for supertypes, card types, and subtypes
     *—including values, negation flags, and {@code AND}/{@code OR} join operators—into
     * ordered lists of {@link SearchFilterTerm} objects.
     */
    @Test
    void buildCriteriaFromRequest_parsesTypeFilterTermsWithNegationAndJoin() {
        Map<String, String[]> params = new HashMap<>();
        params.put("superType", new String[]{"Legendary", "Snow"});
        params.put("superTypeNegated", new String[]{"false", "true"});
        params.put("superTypeJoin", new String[]{"AND", "AND"});

        params.put("cardType", new String[]{"Artifact", "Creature"});
        params.put("cardTypeNegated", new String[]{"false", "false"});
        params.put("cardTypeJoin", new String[]{"AND", "OR"});

        params.put("subType", new String[]{"Human", "Time Lord", "Warrior"});
        params.put("subTypeNegated", new String[]{"false", "false", "true"});
        params.put("subTypeJoin", new String[]{"AND", "OR", "AND"});

        HttpServletRequest req = createMockRequest(params);
        SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);

        // Supertype: [IS Legendary] AND [NOT Snow]
        List<SearchFilterTerm> superTypes = criteria.getSuperTypeTerms();
        assertEquals(2, superTypes.size());
        assertEquals("Legendary", superTypes.get(0).getValue());
        assertFalse(superTypes.get(0).isNegated());
        assertEquals("Snow", superTypes.get(1).getValue());
        assertTrue(superTypes.get(1).isNegated());
        assertFalse(superTypes.get(1).isJoinWithOr());

        // Card Type: [IS Artifact] OR [IS Creature]
        List<SearchFilterTerm> cardTypes = criteria.getCardTypeTerms();
        assertEquals(2, cardTypes.size());
        assertEquals("Artifact", cardTypes.get(0).getValue());
        assertEquals("Creature", cardTypes.get(1).getValue());
        assertTrue(cardTypes.get(1).isJoinWithOr());

        // Subtype: [IS Human] OR [IS Time Lord] AND [NOT Warrior]
        List<SearchFilterTerm> subTypes = criteria.getSubTypeTerms();
        assertEquals(3, subTypes.size());
        assertEquals("Human", subTypes.get(0).getValue());
        assertFalse(subTypes.get(0).isNegated());
        assertEquals("Time Lord", subTypes.get(1).getValue());
        assertFalse(subTypes.get(1).isNegated());
        assertTrue(subTypes.get(1).isJoinWithOr());
        assertEquals("Warrior", subTypes.get(2).getValue());
        assertTrue(subTypes.get(2).isNegated());
        assertFalse(subTypes.get(2).isJoinWithOr());
    }

    /**
     * Verifies that {@link SearchCriteria#buildCriteriaFromRequest} defaults missing
     * negation and join parameter arrays ({@code subTypeNegated} and {@code subTypeJoin})
     * to {@code false} without throwing an exception when parsing multi-value filter terms.
     */
    @Test
    void buildCriteriaFromRequest_handlesMissingNegationOrJoinArraysGracefully() {
        Map<String, String[]> params = new HashMap<>();
        params.put("subType", new String[]{"Elf", "Goblin"});
        // Deliberately omit subTypeNegated and subTypeJoin

        HttpServletRequest req = createMockRequest(params);
        SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);

        List<SearchFilterTerm> subTypes = criteria.getSubTypeTerms();
        assertEquals(2, subTypes.size());
        assertFalse(subTypes.get(0).isNegated());
        assertFalse(subTypes.get(0).isJoinWithOr());
        assertFalse(subTypes.get(1).isNegated());
        assertFalse(subTypes.get(1).isJoinWithOr());
    }

    /**
     * Verifies that {@link SearchCriteria#buildCriteriaFromRequest} accurately parses
     * parallel HTTP request parameter arrays for format legalities ({@code legalityTerm},
     * {@code legalityTermNegated}, and {@code legalityTermJoin}) into an ordered list of
     * {@link SearchFilterTerm} objects with their expected values, negation flags, and join operators.
     */
    @Test
    void buildCriteriaFromRequest_parsesLegalityTermsWithNegationAndJoin() {
        Map<String, String[]> params = new HashMap<>();
        params.put("legalityTerm", new String[]{"legal:commander", "banned:commander", "restricted:vintage"});
        params.put("legalityTermNegated", new String[]{"false", "true", "false"});
        params.put("legalityTermJoin", new String[]{"AND", "OR", "AND"});

        HttpServletRequest req = createMockRequest(params);
        SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);

        List<SearchFilterTerm> legalityTerms = criteria.getLegalityTerms();
        assertEquals(3, legalityTerms.size());

        assertEquals("legal:commander", legalityTerms.get(0).getValue());
        assertFalse(legalityTerms.get(0).isNegated());
        assertFalse(legalityTerms.get(0).isJoinWithOr());

        assertEquals("banned:commander", legalityTerms.get(1).getValue());
        assertTrue(legalityTerms.get(1).isNegated());
        assertTrue(legalityTerms.get(1).isJoinWithOr());

        assertEquals("restricted:vintage", legalityTerms.get(2).getValue());
        assertFalse(legalityTerms.get(2).isNegated());
        assertFalse(legalityTerms.get(2).isJoinWithOr());
    }
}
