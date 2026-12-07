package com.magMan.persistence;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.magMan.scryfall.ScryfallSearchCriteria;
import com.magMan.scryfall.ScryfallSet;
import com.magMan.scryfall.SearchFilterTerm;
import com.magMan.util.PropertiesLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class ScryfallDao implements PropertiesLoader {

    private static final long MIN_DELAY_MS = 550; // Safe for Scryfall's 2 req/sec (500ms) search limit
    private static long lastRequestTime = 0;
    private static final ReentrantLock rateLimitLock = new ReentrantLock();

    private final Logger logger = LogManager.getLogger(this.getClass());
    private final ObjectMapper mapper;
    private final Properties scryProps = loadProperties("/scryfall.properties");
    private final String SCRY_HEADER_USER_AGENT = scryProps.getProperty("scryHeaderUserAgent");
    private final String SCRY_CARDS_URI = scryProps.getProperty("uri");
    private final String SCRY_SETS_URI = scryProps.getProperty("setsUri");
    private final String SCRY_CATALOG_URI = scryProps.getProperty("catalogUri");
    private static final List<String> SUBTYPE_CATALOGS = List.of(
            "artifact-types",
            "battle-types",
            "creature-types",
            "enchantment-types",
            "land-types",
            "planeswalker-types",
            "spell-types"
    );

    public ScryfallDao() {
        this.mapper = new ObjectMapper();
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * Handles ANY combination of search filters in one method.
     *
     * @param criteria
     * @return
     */
    public JsonNode searchScryfall(ScryfallSearchCriteria criteria) {
        String query = buildQueryString(criteria);
        if (query.isEmpty()) {
            return null;
        }

        String uniqueMode = isPresent(criteria.getUniqueMode())
                ? criteria.getUniqueMode().trim().toLowerCase()
                : "cards";

        Client client = ClientBuilder.newClient();
        WebTarget target = client.target(SCRY_CARDS_URI + "search")
                .queryParam("q", query.replace("{", "%7B").replace("}", "%7D"))
                .queryParam("unique", uniqueMode)
                .queryParam("include_extras", criteria.isIncludeExtras())
                .queryParam("include_variations", criteria.isIncludeVariations())
                .queryParam("include_multilingual", criteria.isIncludeMultilingual())
                .queryParam("order", "name");

        return executeAndExtractDataNode(target);
    }

    /**
     * Pure Java query builder: converts a criteria object into Scryfall syntax.
     * Package-private/public so JUnit can test permutations offline with zero API calls!
     *
     * @param criteria
     * @return
     */
    public String buildQueryString(ScryfallSearchCriteria criteria) {
        if (criteria == null) {
            return "";
        }

        List<String> terms = new ArrayList<>();

        // 1. Card Name (supports exact or partial)
        if (isPresent(criteria.getName())) {
            if (criteria.isExactName()) {
                terms.add("!\"" + escapeQuotes(criteria.getName()) + "\"");
            } else {
                terms.add(criteria.getName().trim());
            }
        }

        // 2. Set & Rarity (IS/NOT & AND/OR -> s: and r: in Scryfall)
        appendPrefixedFilterTerms(terms, "s", criteria.getSetCodeTerms());
        appendPrefixedFilterTerms(terms, "r", criteria.getRarityTerms());

        // 3. Oracle Text, Flavor Text, Artist, Language
        if (isPresent(criteria.getOracleText())) {
            terms.add("fo:\"" + escapeQuotes(criteria.getOracleText()) + "\"");
        }
        if (isPresent(criteria.getFlavorText())) {
            terms.add("ft:\"" + escapeQuotes(criteria.getFlavorText()) + "\"");
        }
        if (isPresent(criteria.getArtistName())) {
            terms.add("a:\"" + escapeQuotes(criteria.getArtistName()) + "\"");
        }
        if (isPresent(criteria.getLanguage())) {
            terms.add("lang:" + criteria.getLanguage().trim().toLowerCase());
        }

        // 4. Supertype, Type, and Subtype (IS/NOT & AND/OR -> t: in Scryfall)
        appendPrefixedFilterTerms(terms, "t", criteria.getSuperTypeTerms());
        appendPrefixedFilterTerms(terms, "t", criteria.getCardTypeTerms());
        appendPrefixedFilterTerms(terms, "t", criteria.getSubTypeTerms());

        // 5. Format & Legality (IS/NOT & AND/OR -> legal:, banned:, restricted:, -legal:)
        appendLegalityFilterTerms(terms, criteria.getLegalityTerms());

        // 6. Mana Cost & Colors
        if (criteria.isNoManaCost()) {
            terms.add("-has:manacost");
        } else if (isPresent(criteria.getManaCost())) {
            terms.add("m:" + criteria.getManaCost().trim());
        }

        if (criteria.getColors() != null && !criteria.getColors().isEmpty()) {
            String colorStr = String.join("", criteria.getColors()).toUpperCase();
            String searchType = isPresent(criteria.getColorSearchType())
                    ? criteria.getColorSearchType().trim().toLowerCase()
                    : "include";

            switch (searchType) {
                case "exactly":
                    terms.add("c=" + colorStr);
                    break;
                case "exclude":
                    terms.add("-c:" + colorStr);
                    break;
                case "within":
                    terms.add("c<=" + colorStr);
                    break;
                case "include":
                default:
                    terms.add("c:" + colorStr);
                    break;
            }
        }

        if (criteria.getColorIdentity() != null && !criteria.getColorIdentity().isEmpty()) {
            String identityStr = String.join("", criteria.getColorIdentity()).toUpperCase();
            String idSearchType = isPresent(criteria.getColorIdentitySearchType())
                    ? criteria.getColorIdentitySearchType().trim().toLowerCase()
                    : "within";

            switch (idSearchType) {
                case "exactly":
                    terms.add("identity=" + identityStr);
                    break;
                case "include":
                    terms.add("identity:" + identityStr);
                    break;
                case "exclude":
                    terms.add("-identity:" + identityStr);
                    break;
                case "within":
                default:
                    terms.add("identity<=" + identityStr);
                    break;
            }
        }

        // 7. Stats: CMC (Integer) and Power/Toughness/Loyalty (String)
        if (criteria.getCmc() != null) {
            appendStatTerm(terms, "cmc", criteria.getCmcOperator(), String.valueOf(criteria.getCmc()));
        }
        appendStatTerm(terms, "pow", criteria.getPowerOperator(), criteria.getPower());
        appendStatTerm(terms, "tou", criteria.getToughnessOperator(), criteria.getToughness());
        appendStatTerm(terms, "loy", criteria.getLoyaltyOperator(), criteria.getLoyalty());

        // 8. Exclude digital-only cards unless explicitly searching a digital set
        if (!terms.isEmpty()) {
            terms.add("not:digital");
        }

        return String.join(" ", terms);
    }

    /**
     *
     * @param initialTarget
     * @return
     */
    private JsonNode executeAndExtractDataNode(WebTarget initialTarget) {
        Client client = ClientBuilder.newClient();
        ArrayNode combinedData = mapper.createArrayNode();
        String nextUrl = initialTarget.getUri().toString();

        try {
            while (nextUrl != null) {
                enforceRateLimit();
                WebTarget currentTarget = client.target(nextUrl);
                Response response = currentTarget.request(MediaType.APPLICATION_JSON)
                        .header("User-Agent", SCRY_HEADER_USER_AGENT)
                        .get();

                if (response.getStatus() == 200) {
                    String body = response.readEntity(String.class);
                    JsonNode rootNode = mapper.readTree(body);
                    String objectType = rootNode.path("object").asText();

                    if ("list".equals(objectType)) {
                        JsonNode dataArrayNode = rootNode.get("data");
                        if (dataArrayNode != null && dataArrayNode.isArray()) {
                            combinedData.addAll((ArrayNode) dataArrayNode);
                        }

                        if (rootNode.path("has_more").asBoolean(false) && rootNode.hasNonNull("next_page")) {
                            nextUrl = rootNode.get("next_page").asText();
                        } else {
                            nextUrl = null;
                        }
                    } else if ("card".equals(objectType)) {
                        combinedData.add(rootNode);
                        nextUrl = null;
                    } else {
                        nextUrl = null;
                    }
                } else {
                    nextUrl = null;
                }
            }
        } catch (Exception e) {
            logger.error("Failed to retrieve or parse data from Scryfall: {}", e.getMessage(), e);
        }

        return combinedData.isEmpty() ? null : combinedData;
    }

    /**
     * Helper to retrieve a single Scryfall catalog endpoint and add its string entries to targetSet.
     */
    private void fetchCatalogItems(String catalogName, Set<String> targetSet) {
        Client client = ClientBuilder.newClient();
        try {
            enforceRateLimit();
            WebTarget target = client.target(SCRY_CATALOG_URI + catalogName);
            Response response = target.request(MediaType.APPLICATION_JSON)
                    .header("User-Agent", SCRY_HEADER_USER_AGENT)
                    .get();

            if (response.getStatus() == 200) {
                String body = response.readEntity(String.class);
                JsonNode rootNode = mapper.readTree(body);
                JsonNode dataArray = rootNode.get("data");
                if (dataArray != null && dataArray.isArray()) {
                    for (JsonNode item : dataArray) {
                        String val = item.asText();
                        if (isPresent(val)) {
                            targetSet.add(val.trim());
                        }
                    }
                }
            } else {
                logger.warn("Scryfall catalog '{}' returned HTTP {}", catalogName, response.getStatus());
            }
        } catch (Exception e) {
            logger.error("Failed to fetch Scryfall catalog '{}': {}", catalogName, e.getMessage(), e);
        }
    }

    /**
     * Fetches all official MTG supertypes from Scryfall's catalog API.
     *
     * @return alphabetically sorted list of supertypes
     */
    public List<String> getAllSuperTypes() {
        Set<String> items = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        fetchCatalogItems("supertypes", items);
        return new ArrayList<>(items);
    }

    /**
     * Fetches all official MTG card types from Scryfall's catalog API.
     *
     * @return alphabetically sorted list of card types
     */
    public List<String> getAllCardTypes() {
        Set<String> items = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        fetchCatalogItems("card-types", items);
        return new ArrayList<>(items);
    }

    /**
     * Fetches all subtype catalogs from Scryfall, deduplicates, and sorts alphabetically.
     *
     * @return sorted list of all MTG subtypes
     */
    public List<String> getAllSubtypes() {
        Set<String> uniqueSubtypes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String catalogName : SUBTYPE_CATALOGS) {
            fetchCatalogItems(catalogName, uniqueSubtypes);
        }
        return new ArrayList<>(uniqueSubtypes);
    }

    /**
     *
     * @return
     */
    public List<ScryfallSet> getAllSets() {
        List<ScryfallSet> sets = new ArrayList<>();
        Client client = ClientBuilder.newClient();
        WebTarget target = client.target(SCRY_SETS_URI);

        JsonNode dataNode = executeAndExtractDataNode(target);
        if (dataNode != null && dataNode.isArray()) {
            for (JsonNode node: dataNode) {
                try {
                    ScryfallSet set = mapper.treeToValue(node, ScryfallSet.class);
                    if (!set.isSetDigital()) {
                        sets.add(set);
                    }
                } catch (Exception e) {
                    logger.error("Failed to parse ScryfallSet: {}", e.getMessage(), e);
                }
            }
        }
        sets.sort(Comparator.comparing(ScryfallSet::getSetName, String.CASE_INSENSITIVE_ORDER));
        return sets;
    }

    /**
     * Dynamically fetches all supported MTG formats by inspecting the "legalities"
     * object on a canonical card ("Lightning Bolt") from Scryfall's API.
     *
     * @return Map of raw Scryfall format key -> display label, sorted alphabetically by display label
     */
    public Map<String, String> getAllFormats() {
        List<Map.Entry<String, String>> entries = new ArrayList<>();

        Client client = ClientBuilder.newClient();
        WebTarget target = client.target(SCRY_CARDS_URI + "named")
                .queryParam("exact", "Lightning Bolt");
        JsonNode dataNode = executeAndExtractDataNode(target);

        if (dataNode != null && dataNode.isArray() && !dataNode.isEmpty()) {
            JsonNode legalitiesNode = dataNode.get(0).get("legalities");
            if (legalitiesNode != null && legalitiesNode.isObject()) {
                Iterator<String> fieldNames = legalitiesNode.fieldNames();
                while (fieldNames.hasNext()) {
                    String rawFormat = fieldNames.next().trim().toLowerCase();
                    if (isPresent(rawFormat)) {
                        entries.add(Map.entry(rawFormat, formatDisplayLabel(rawFormat)));
                    }
                }
            }
        } else {
            logger.warn("Could not fetch live formats from Scryfall /cards/named.");
        }

        entries.sort(Map.Entry.comparingByValue(String.CASE_INSENSITIVE_ORDER));

        Map<String, String> sortedFormats = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : entries) {
            sortedFormats.put(entry.getKey(), entry.getValue());
        }
        return sortedFormats;
    }

    /**
     * Algorithmically converts raw Scryfall format keys (e.g., "paupercommander",
     * "standardbrawl", "predh", "tlr") into readable display labels.
     *
     * @param rawFormatKey
     * @return
     */
    private String formatDisplayLabel(String rawFormatKey) {
        String spaced = rawFormatKey
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("(?<=[a-z])(brawl|commander|school)$", " $1");

        String[] parts = spaced.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                if (!part.matches(".*[aeiouy].*")) {
                    sb.append(part.toUpperCase());
                } else if (part.endsWith("dh") && part.length() > 2) {
                    sb.append(Character.toUpperCase(part.charAt(0)))
                            .append(part.substring(1, part.length() - 2).toLowerCase())
                            .append("DH");
                } else {
                    sb.append(Character.toUpperCase(part.charAt(0)))
                            .append(part.substring(1).toLowerCase());
                }
            }
        }
        return sb.toString();
    }

    /**
     *
     * @param uuid
     * @return
     */
    public JsonNode getPrintingByUuid(String uuid) {
        if (uuid == null || uuid.trim().isEmpty()) {
            return null;
        }
        Client client = ClientBuilder.newClient();
        WebTarget target = client.target(SCRY_CARDS_URI + uuid.trim());
        return executeAndExtractDataNode(target);
    }

    /**
     * Converts a list of SearchFilterTerms into Scryfall prefix syntax (e.g., s:, r:, t:),
     * supporting IS/NOT negation, multi-word quoting, and AND/OR grouping.
     */
    private void appendPrefixedFilterTerms(List<String> terms, String prefix, List<SearchFilterTerm> filterTerms) {
        if (filterTerms == null || filterTerms.isEmpty()) {
            return;
        }

        List<List<String>> andGroups = new ArrayList<>();
        List<String> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : filterTerms) {
            if (term == null || !isPresent(term.getValue())) {
                continue;
            }

            String cleaned = term.getValue().trim().toLowerCase();
            String formattedValue = cleaned.contains(" ")
                    ? "\"" + escapeQuotes(cleaned) + "\""
                    : cleaned;
            String token = (term.isNegated() ? "-" : "") + prefix + ":" + formattedValue;

            if (!currentOrGroup.isEmpty() && !term.isJoinWithOr()) {
                andGroups.add(currentOrGroup);
                currentOrGroup = new ArrayList<>();
            }
            currentOrGroup.add(token);
        }

        if (!currentOrGroup.isEmpty()) {
            andGroups.add(currentOrGroup);
        }

        for (List<String> orGroup : andGroups) {
            if (orGroup.size() == 1) {
                terms.add(orGroup.get(0));
            } else {
                terms.add("(" + String.join(" OR ", orGroup) + ")");
            }
        }
    }

    /**
     *
     * @param terms
     * @param prefix
     * @param operator
     * @param value
     */
    private void appendStatTerm(List<String> terms, String prefix, String operator, String value) {
        if (isPresent(value)) {
            String op = isPresent(operator) ? operator.trim() : "=";
            terms.add(prefix + op + value.trim());
        }
    }

    /**
     * Converts paired legality:format SearchFilterTerms (e.g., "legal:commander", "not_legal:standard")
     * into Scryfall legality syntax, supporting IS/NOT negation and AND/OR grouping.
     *
     * @param terms
     * @param filterTerms
     */
    private void appendLegalityFilterTerms(List<String> terms, List<SearchFilterTerm> filterTerms) {
        if (filterTerms == null || filterTerms.isEmpty()) {
            return;
        }

        List<List<String>> andGroups = new ArrayList<>();
        List<String> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : filterTerms) {
            if (term == null || !isPresent(term.getValue())) {
                continue;
            }

            String[] parts = term.getValue().trim().toLowerCase().split(":", 2);
            if (parts.length != 2 || !isPresent(parts[0]) || !isPresent(parts[1])) {
                continue;
            }

            String status = parts[0].trim().replace(' ', '_');
            String format = parts[1].trim();
            boolean isNegated = term.isNegated();

            if ("not_legal".equals(status)) {
                status = "legal";
                isNegated = !isNegated;
            }

            String token = (isNegated ? "-" : "") + status + ":" + format;

            if (!currentOrGroup.isEmpty() && !term.isJoinWithOr()) {
                andGroups.add(currentOrGroup);
                currentOrGroup = new ArrayList<>();
            }
            currentOrGroup.add(token);
        }

        if (!currentOrGroup.isEmpty()) {
            andGroups.add(currentOrGroup);
        }

        for (List<String> orGroup : andGroups) {
            if (orGroup.size() == 1) {
                terms.add(orGroup.get(0));
            } else {
                terms.add("(" + String.join(" OR ", orGroup) + ")");
            }
        }
    }

    /**
     *
     */
    private static void enforceRateLimit() {
        rateLimitLock.lock();
        try {
            long now = System.currentTimeMillis();
            long elapsed = now - lastRequestTime;
            if (elapsed < MIN_DELAY_MS) {
                try {
                    Thread.sleep(MIN_DELAY_MS - elapsed);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            lastRequestTime = System.currentTimeMillis();
        } finally {
            rateLimitLock.unlock();
        }
    }

    /**
     *
     * @param value
     * @return
     */
    private boolean isPresent(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     *
     * @param input
     * @return
     */
    private String escapeQuotes(String input) {
        return input.trim().replace("\"", "\\\"");
    }
}
