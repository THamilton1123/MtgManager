package com.magMan.persistence;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.magMan.scryfall.SearchCriteria;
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
     * Executes a card search against Scryfall's {@code /cards/search} API endpoint using
     * the query string generated from the provided {@link SearchCriteria}. Escapes curly
     * braces in mana symbols ({@code {` -> {@code %7B}, {@code `} -> {@code %7D}) so JAX-RS
     * URI template parsing does not fail, applies unique deduplication and inclusion
     * flags (extras, variations, multilingual), orders results alphabetically by name,
     * and aggregates all paginated result pages.
     *
     * @param criteria the {@link SearchCriteria} containing the user's selected search filters
     * @return a Jackson {@link JsonNode} array containing all matching Scryfall card objects,
     *         or {@code null} if the generated query is empty or no matches are found
     */
    public JsonNode searchScryfall(SearchCriteria criteria) {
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
     * Converts a {@link SearchCriteria} instance into a Scryfall search query string.
     * Translates active filters—including exact or partial card name, sets, rarities,
     * Oracle rules text, flavor text, artist, language, supertypes, card types, subtypes,
     * format legalities, mana cost (or absence thereof), color/color identity constraints,
     * and numeric card statistics (CMC, power, toughness, loyalty)—into Scryfall query syntax,
     * appending {@code not:digital} whenever at least one filter term is present.
     *
     * @param criteria the {@link SearchCriteria} object containing the user's selected search parameters
     * @return a space-delimited Scryfall query string, or an empty string if {@code criteria} is {@code null} or has no active filters
     */
    public String buildQueryString(SearchCriteria criteria) {
        if (criteria == null) {
            return "";
        }

        List<String> terms = new ArrayList<>();

        appendNameTerm(terms, criteria);
        appendPrefixedFilterTerms(terms, "s", criteria.getSetCodeTerms());
        appendPrefixedFilterTerms(terms, "r", criteria.getRarityTerms());
        appendTextAndMetadataTerms(terms, criteria);
        appendTypeTerms(terms, criteria);
        appendLegalityFilterTerms(terms, criteria.getLegalityTerms());
        appendManaAndColorTerms(terms, criteria);
        appendStatTerms(terms, criteria);

        if (!terms.isEmpty()) {
            terms.add("not:digital");
        }

        return String.join(" ", terms);
    }

    /**
     * Appends an exact or partial card name search term to {@code terms} when present.
     *
     * @param terms    the mutable list of Scryfall query tokens to append to
     * @param criteria the {@link SearchCriteria} containing the card name filter
     */
    private void appendNameTerm(List<String> terms, SearchCriteria criteria) {
        if (!isPresent(criteria.getName())) {
            return;
        }
        if (criteria.isExactName()) {
            terms.add("!\"" + escapeQuotes(criteria.getName()) + "\"");
        } else {
            terms.add(criteria.getName().trim());
        }
    }

    /**
     * Appends Oracle rules text ({@code fo:}), flavor text ({@code ft:}), artist ({@code a:}),
     * and language ({@code lang:}) query terms to {@code terms} when present.
     *
     * @param terms    the mutable list of Scryfall query tokens to append to
     * @param criteria the {@link SearchCriteria} containing text and metadata filters
     */
    private void appendTextAndMetadataTerms(List<String> terms, SearchCriteria criteria) {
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
    }

    /**
     * Appends supertype, card type, and subtype query tokens ({@code t:}) to {@code terms}.
     *
     * @param terms    the mutable list of Scryfall query tokens to append to
     * @param criteria the {@link SearchCriteria} containing type filter term lists
     */
    private void appendTypeTerms(List<String> terms, SearchCriteria criteria) {
        appendPrefixedFilterTerms(terms, "t", criteria.getSuperTypeTerms());
        appendPrefixedFilterTerms(terms, "t", criteria.getCardTypeTerms());
        appendPrefixedFilterTerms(terms, "t", criteria.getSubTypeTerms());
    }

    /**
     * Appends mana cost ({@code m:} or {@code -has:manacost}), card color ({@code c}),
     * and color identity ({@code identity}) query tokens to {@code terms}.
     *
     * @param terms    the mutable list of Scryfall query tokens to append to
     * @param criteria the {@link SearchCriteria} containing mana and color filters
     */
    private void appendManaAndColorTerms(List<String> terms, SearchCriteria criteria) {
        if (criteria.isNoManaCost()) {
            terms.add("-has:manacost");
        } else if (isPresent(criteria.getManaCost())) {
            terms.add("m:" + criteria.getManaCost().trim());
        }

        appendColorCriteria(terms, criteria.getColors(), criteria.getColorSearchType(), "c", "include");
        appendColorCriteria(terms, criteria.getColorIdentity(), criteria.getColorIdentitySearchType(), "identity", "within");
    }

    /**
     * Formats a color or color-identity constraint list using the requested comparison mode
     * ({@code exactly}, {@code exclude}, {@code within}, or {@code include}) and appends it to {@code terms}.
     *
     * @param terms         the mutable list of Scryfall query tokens to append to
     * @param colors        the selected mana color codes (e.g., {@code "W"}, {@code "U"}, {@code "B"}, {@code "R"}, {@code "G"})
     * @param rawSearchType the requested comparison mode; defaults to {@code defaultMode} if blank
     * @param fieldPrefix   the Scryfall field prefix ({@code "c"} or {@code "identity"})
     * @param defaultMode   the fallback comparison mode when {@code rawSearchType} is null or blank
     */
    private void appendColorCriteria(List<String> terms,
                                     List<String> colors,
                                     String rawSearchType,
                                     String fieldPrefix,
                                     String defaultMode) {
        if (colors == null || colors.isEmpty()) {
            return;
        }

        String colorStr = String.join("", colors).toUpperCase();
        String searchType = isPresent(rawSearchType)
                ? rawSearchType.trim().toLowerCase()
                : defaultMode;

        switch (searchType) {
            case "exactly":
                terms.add(fieldPrefix + "=" + colorStr);
                break;
            case "exclude":
                terms.add("-" + fieldPrefix + ":" + colorStr);
                break;
            case "within":
                terms.add(fieldPrefix + "<=" + colorStr);
                break;
            case "include":
            default:
                terms.add(fieldPrefix + ":" + colorStr);
                break;
        }
    }

    /**
     * Appends numeric card statistic terms (CMC, power, toughness, and loyalty) to {@code terms}.
     *
     * @param terms    the mutable list of Scryfall query tokens to append to
     * @param criteria the {@link SearchCriteria} containing numeric stat values and operators
     */
    private void appendStatTerms(List<String> terms, SearchCriteria criteria) {
        if (criteria.getCmc() != null) {
            appendStatTerm(terms, "cmc", criteria.getCmcOperator(), String.valueOf(criteria.getCmc()));
        }
        appendStatTerm(terms, "pow", criteria.getPowerOperator(), criteria.getPower());
        appendStatTerm(terms, "tou", criteria.getToughnessOperator(), criteria.getToughness());
        appendStatTerm(terms, "loy", criteria.getLoyaltyOperator(), criteria.getLoyalty());
    }

    /**
     * Executes an HTTP GET request against the provided Scryfall {@link WebTarget}, enforcing
     * rate limits between requests and automatically following {@code next_page} pagination links
     * for {@code "list"} responses. Handles both paginated {@code "list"} payloads and single
     * {@code "card"} objects, aggregating all returned items into a combined JSON array.
     *
     * @param initialTarget the configured JAX-RS {@link WebTarget} representing the initial Scryfall API request
     * @return a Jackson {@link JsonNode} array containing all extracted JSON objects, or {@code null}
     *         if no items were returned or an HTTP/parsing error occurred
     */
    private JsonNode executeAndExtractDataNode(WebTarget initialTarget) {
        Client client = ClientBuilder.newClient();
        ArrayNode combinedData = mapper.createArrayNode();
        String nextUrl = initialTarget.getUri().toString();

        try {
            while (nextUrl != null) {
                enforceRateLimit();
                Response response = client.target(nextUrl)
                        .request(MediaType.APPLICATION_JSON)
                        .header("User-Agent", SCRY_HEADER_USER_AGENT)
                        .get();

                if (response.getStatus() != 200) {
                    break;
                }

                JsonNode rootNode = mapper.readTree(response.readEntity(String.class));
                nextUrl = processResponsePage(rootNode, combinedData);
            }
        } catch (Exception e) {
            logger.error("Failed to retrieve or parse data from Scryfall: {}", e.getMessage(), e);
        }

        return combinedData.isEmpty() ? null : combinedData;
    }

    /**
     * Extracts items from a parsed Scryfall JSON response node into {@code combinedData}
     * and returns the next pagination URL if additional pages remain.
     *
     * @param rootNode     the parsed root {@link JsonNode} returned by Scryfall
     * @param combinedData the accumulating {@link ArrayNode} of card or set items
     * @return the {@code next_page} URL string if more pages exist, or {@code null} when pagination is complete
     */
    private String processResponsePage(JsonNode rootNode, ArrayNode combinedData) {
        String objectType = rootNode.path("object").asText();

        if ("list".equals(objectType)) {
            JsonNode dataArrayNode = rootNode.get("data");
            if (dataArrayNode != null && dataArrayNode.isArray()) {
                combinedData.addAll((ArrayNode) dataArrayNode);
            }
            boolean hasMore = rootNode.path("has_more").asBoolean(false);
            return (hasMore && rootNode.hasNonNull("next_page"))
                    ? rootNode.get("next_page").asText()
                    : null;
        }

        if ("card".equals(objectType)) {
            combinedData.add(rootNode);
        }
        return null;
    }

    /**
     * Fetches a named catalog from Scryfall's {@code /catalog/} API endpoint while enforcing
     * rate limits, extracts all non-blank string entries from the response's {@code data} array,
     * and adds the trimmed values into the provided target set.
     *
     * @param catalogName the Scryfall catalog endpoint slug to query (e.g., {@code "supertypes"}, {@code "card-types"})
     * @param targetSet   the mutable {@link Set} to populate with trimmed catalog items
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
     * Fetches all official Magic: The Gathering supertypes from Scryfall's {@code supertypes}
     * catalog endpoint, deduplicates them, and returns them sorted alphabetically (case-insensitive).
     *
     * @return a sorted {@link List} of all official MTG supertype names
     */
    public List<String> getAllSuperTypes() {
        Set<String> items = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        fetchCatalogItems("supertypes", items);
        return new ArrayList<>(items);
    }

    /**
     * Fetches all official Magic: The Gathering card types from Scryfall's {@code card-types}
     * catalog endpoint, deduplicates them, and returns them sorted alphabetically (case-insensitive).
     *
     * @return a sorted {@link List} of all official MTG card type names
     */
    public List<String> getAllCardTypes() {
        Set<String> items = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        fetchCatalogItems("card-types", items);
        return new ArrayList<>(items);
    }

    /**
     * Fetches all official Magic: The Gathering subtypes across every subtype catalog defined
     * in {@link #SUBTYPE_CATALOGS} (artifacts, battles, creatures, enchantments, lands,
     * planeswalkers, and spells), deduplicates them, and returns them sorted alphabetically
     * (case-insensitive).
     *
     * @return a sorted {@link List} of all unique MTG subtype names
     */
    public List<String> getAllSubtypes() {
        Set<String> uniqueSubtypes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String catalogName : SUBTYPE_CATALOGS) {
            fetchCatalogItems(catalogName, uniqueSubtypes);
        }
        return new ArrayList<>(uniqueSubtypes);
    }

    /**
     * Fetches all Magic: The Gathering sets from Scryfall's {@code /sets/} endpoint,
     * deserializes them into {@link ScryfallSet} objects, excludes digital-only sets,
     * and returns the remaining sets sorted alphabetically by set name (case-insensitive).
     *
     * @return a sorted {@link List} of non-digital {@link ScryfallSet} instances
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
     * Dynamically retrieves all Magic: The Gathering formats supported by Scryfall by querying
     * a canonical card ({@code "Lightning Bolt"}) from {@code /cards/named} and inspecting its
     * {@code legalities} object keys. Maps each raw lowercase format key to a human-readable
     * display label and returns the entries in a {@link LinkedHashMap} sorted alphabetically by
     * display label (case-insensitive).
     *
     * @return a {@link Map} of raw Scryfall format keys to formatted display labels, ordered
     *         alphabetically by display label (or an empty map if the API request fails)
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
     * Converts a raw Scryfall format key (such as {@code "paupercommander"},
     * {@code "standardbrawl"}, {@code "predh"}, or {@code "tlr"}) into a human-readable
     * display label. Splits underscores, hyphens, and compound suffixes ({@code brawl},
     * {@code commander}, {@code school}), capitalizes acronyms lacking vowels and trailing
     * {@code "dh"} abbreviations, and applies title case to standard words.
     *
     * @param rawFormatKey the raw lowercase Scryfall format key to format
     * @return the formatted human-readable format display label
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
     * Appends a numeric or stat comparison term (such as {@code cmc=3}, {@code pow>=4},
     * {@code tou<=2}, or {@code loy=5}) to {@code terms} when {@code value} is present,
     * defaulting the comparison operator to {@code "="} if null or blank.
     *
     * @param terms    the mutable list of Scryfall query tokens to append to
     * @param prefix   the Scryfall stat field prefix (e.g., {@code "cmc"}, {@code "pow"}, {@code "tou"}, or {@code "loy"})
     * @param operator the comparison operator ({@code "="}, {@code "<"}, {@code "<="}, {@code ">"}, or {@code ">="}); defaults to {@code "="}
     * @param value    the target stat value to compare against; ignored if null or blank
     */
    private void appendStatTerm(List<String> terms, String prefix, String operator, String value) {
        if (isPresent(value)) {
            String op = isPresent(operator) ? operator.trim() : "=";
            terms.add(prefix + op + value.trim());
        }
    }

    /**
     * Converts a list of {@link SearchFilterTerm} objects into Scryfall prefixed query tokens
     * (such as {@code s:}, {@code r:}, or {@code t:}) and appends them to {@code terms}.
     * Normalizes values to lowercase, quotes multi-word values, prefixes negated terms with
     * {@code -}, and wraps sequential {@code OR}-joined terms in parenthesized {@code (A OR B)} groups.
     *
     * @param terms       the mutable list of Scryfall query tokens to append to
     * @param prefix      the Scryfall search field prefix (e.g., {@code "s"}, {@code "r"}, or {@code "t"})
     * @param filterTerms the ordered list of {@link SearchFilterTerm} criteria to format; ignored if null or empty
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
            String token = formatPrefixedToken(prefix, term);
            currentOrGroup = addTokenToGroup(andGroups, currentOrGroup, token, term.isJoinWithOr());
        }

        appendGroupedTokens(terms, andGroups, currentOrGroup);
    }

    /**
     * Converts paired {@code status:format} {@link SearchFilterTerm} items (such as
     * {@code "legal:commander"} or {@code "not_legal:standard"}) into Scryfall legality query
     * syntax and appends them to {@code terms}. Translates {@code "not_legal"} into negated
     * {@code -legal:format} syntax (inverting double negations when {@code isNegated} is
     * {@code true}) and groups sequential {@code OR}-joined terms in parentheses.
     *
     * @param terms       the mutable list of Scryfall query tokens to append to
     * @param filterTerms the ordered list of paired {@code status:format} {@link SearchFilterTerm}
     *                    criteria to format; ignored if null or empty
     */
    private void appendLegalityFilterTerms(List<String> terms, List<SearchFilterTerm> filterTerms) {
        if (filterTerms == null || filterTerms.isEmpty()) {
            return;
        }

        List<List<String>> andGroups = new ArrayList<>();
        List<String> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : filterTerms) {
            String token = formatLegalityToken(term);
            if (token == null) {
                continue;
            }
            currentOrGroup = addTokenToGroup(andGroups, currentOrGroup, token, term.isJoinWithOr());
        }

        appendGroupedTokens(terms, andGroups, currentOrGroup);
    }

    /**
     * Formats a single {@link SearchFilterTerm} into a {@code prefix:value} Scryfall token,
     * quoting multi-word values and prepending {@code -} if negated.
     *
     * @param prefix the Scryfall field prefix
     * @param term   the validated filter term
     * @return the formatted Scryfall query token
     */
    private String formatPrefixedToken(String prefix, SearchFilterTerm term) {
        String cleaned = term.getValue().trim().toLowerCase();
        String formattedValue = cleaned.contains(" ")
                ? "\"" + escapeQuotes(cleaned) + "\""
                : cleaned;
        return (term.isNegated() ? "-" : "") + prefix + ":" + formattedValue;
    }

    /**
     * Parses and formats a single paired {@code status:format} {@link SearchFilterTerm} into
     * a Scryfall legality token, or returns {@code null} if the term is null, blank, or malformed.
     *
     * @param term the legality filter term to parse
     * @return the formatted Scryfall legality token, or {@code null} if invalid
     */
    private String formatLegalityToken(SearchFilterTerm term) {
        if (term == null || !isPresent(term.getValue())) {
            return null;
        }

        String[] parts = term.getValue().trim().toLowerCase().split(":", 2);
        if (parts.length != 2 || !isPresent(parts[0]) || !isPresent(parts[1])) {
            return null;
        }

        String status = parts[0].trim().replace(' ', '_');
        String format = parts[1].trim();
        boolean isNegated = term.isNegated();

        if ("not_legal".equals(status)) {
            status = "legal";
            isNegated = !isNegated;
        }

        return (isNegated ? "-" : "") + status + ":" + format;
    }

    /**
     * Adds a formatted token to the active {@code OR} group, starting a new {@code AND}-separated
     * group whenever {@code joinWithOr} is {@code false}.
     *
     * @param andGroups      the list of completed {@code OR} groups
     * @param currentOrGroup the active {@code OR} group being accumulated
     * @param token          the formatted Scryfall query token to add
     * @param joinWithOr     {@code true} to join with the previous term via {@code OR}; {@code false} for {@code AND}
     * @return the active {@code OR} group after adding {@code token}
     */
    private List<String> addTokenToGroup(List<List<String>> andGroups,
                                         List<String> currentOrGroup,
                                         String token,
                                         boolean joinWithOr) {
        if (!currentOrGroup.isEmpty() && !joinWithOr) {
            andGroups.add(currentOrGroup);
            currentOrGroup = new ArrayList<>();
        }
        currentOrGroup.add(token);
        return currentOrGroup;
    }

    /**
     * Finalizes any remaining {@code OR} group and appends all groups to {@code terms},
     * wrapping multi-item {@code OR} groups in parentheses.
     *
     * @param terms          the mutable list of top-level Scryfall query tokens
     * @param andGroups      the list of accumulated {@code OR} groups
     * @param currentOrGroup the trailing {@code OR} group to flush
     */
    private void appendGroupedTokens(List<String> terms,
                                     List<List<String>> andGroups,
                                     List<String> currentOrGroup) {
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
     * Enforces a thread-safe minimum delay ({@value #MIN_DELAY_MS} milliseconds) between
     * consecutive outbound Scryfall API requests using {@link #rateLimitLock}, sleeping the
     * calling thread as needed to respect Scryfall's rate-limit guidelines.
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
     * Checks whether a {@link String} is non-null and contains at least one non-whitespace character.
     *
     * @param value the {@link String} to inspect
     * @return {@code true} if {@code value} is not {@code null} and not blank; {@code false} otherwise
     */
    private boolean isPresent(String value) {
        return value != null && !value.trim().isEmpty();
    }

    /**
     * Trims leading and trailing whitespace from an input string and escapes double quotes
     * ({@code "} to {@code \"}) so the value can be safely embedded inside a quoted Scryfall
     * query expression.
     *
     * @param input the raw non-null string to trim and escape
     * @return the trimmed string with double quotes backslash-escaped
     */
    private String escapeQuotes(String input) {
        return input.trim().replace("\"", "\\\"");
    }
}
