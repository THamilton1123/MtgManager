package com.magMan.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.magMan.entity.Card;
import com.magMan.persistence.ScryfallDao;
import com.magMan.scryfall.Printing;
import com.magMan.scryfall.SearchCriteria;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.annotation.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Servlet to search the Scryfall API and display paginated card results.
 * @author thamilton12
 */
@WebServlet(
        urlPatterns = {"/searchScryfall"}
)
public class SearchScryfall extends HttpServlet {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<Integer> ALLOWED_PAGE_SIZES = Set.of(10, 25, 50, 100);
    private static final String PARAM_PAGE_SIZE = "pageSize";
    private static final String PARAM_SORT_FIELD = "sortField";
    private static final String PARAM_SORT_DIR = "sortDir";
    private static final Set<String> PAGING_PARAMS = Set.of("page", PARAM_PAGE_SIZE, PARAM_SORT_FIELD, PARAM_SORT_DIR);

    private final Logger logger;
    private final ObjectMapper mapper;
    private final ScryfallDao scryfallDao;

    public SearchScryfall() {
        this.logger = LogManager.getLogger(this.getClass());
        this.mapper = new ObjectMapper();
        this.mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        this.scryfallDao = new ScryfallDao();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String submitAction = req.getParameter("submit");
        if (!"search".equals(submitAction)) {
            resp.sendRedirect("index.jsp");
            return;
        }

        SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);
        if (scryfallDao.buildQueryString(criteria).isEmpty()) {
            resp.sendRedirect("index.jsp");
            return;
        }

        JsonNode dataArrayNode = scryfallDao.searchScryfall(criteria);
        List<Printing> returnedPrintings = convertDataNodeToPrintingList(dataArrayNode);
        List<Card> allCards = convertPrintingListToCardList(returnedPrintings, dataArrayNode);

        applyPaginationAndSorting(req, allCards);
        req.setAttribute("searchLocation", "Scryfall");

        RequestDispatcher dispatcher = req.getRequestDispatcher("/results.jsp");
        dispatcher.forward(req, resp);
    }

    /**
     * Sorts the retrieved Scryfall {@link Card} list, slices the requested page, and
     * populates pagination and sorting request attributes for {@code results.jsp}.
     *
     * @param req      the incoming {@link HttpServletRequest}
     * @param allCards the complete list of matching {@link Card} objects from Scryfall
     */
    private void applyPaginationAndSorting(HttpServletRequest req, List<Card> allCards) {
        int page = Math.max(1, parseIntOrDefault(req.getParameter("page"), 1));
        int rawSize = parseIntOrDefault(req.getParameter(PARAM_PAGE_SIZE), DEFAULT_PAGE_SIZE);
        int pageSize = ALLOWED_PAGE_SIZES.contains(rawSize) ? rawSize : DEFAULT_PAGE_SIZE;

        String rawSortField = req.getParameter(PARAM_SORT_FIELD);
        String sortField = (rawSortField != null && !rawSortField.trim().isEmpty())
                ? rawSortField.trim()
                : "cardName";
        String sortDir = "desc".equalsIgnoreCase(req.getParameter(PARAM_SORT_DIR)) ? "desc" : "asc";

        sortCards(allCards, sortField, "desc".equals(sortDir));

        long totalCount = allCards.size();
        int totalPages = (int) Math.max(1, Math.ceil((double) totalCount / pageSize));
        if (page > totalPages) {
            page = totalPages;
        }

        int fromIndex = Math.min((page - 1) * pageSize, allCards.size());
        int toIndex = Math.min(fromIndex + pageSize, allCards.size());
        List<Card> pageSlice = allCards.subList(fromIndex, toIndex);

        req.setAttribute("cards", pageSlice);
        req.setAttribute("totalCardsCount", totalCount);
        req.setAttribute("currentPage", page);
        req.setAttribute(PARAM_PAGE_SIZE, pageSize);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute(PARAM_SORT_FIELD, sortField);
        req.setAttribute(PARAM_SORT_DIR, sortDir);
        req.setAttribute("isPaginated", true);
        req.setAttribute("pagingServlet", "searchScryfall");
        req.setAttribute("baseFilterQuery", buildBaseFilterQuery(req));
    }

    /**
     * Sorts {@code cards} in place by the selected table column and direction.
     *
     * @param cards      the mutable list of {@link Card} objects to sort
     * @param sortField  the column identifier ({@code "scryfallUuid"}, {@code "cardCmc"}, {@code "cardType"}, or {@code "cardName"})
     * @param descending {@code true} for descending order, {@code false} for ascending
     */
    private void sortCards(List<Card> cards, String sortField, boolean descending) {
        Comparator<Card> comparator;
        switch (sortField) {
            case "scryfallUuid":
                comparator = Comparator.comparing(Card::getScryfallUuid, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
                break;
            case "cardCmc":
                comparator = Comparator.comparing(Card::getCardCmc, Comparator.nullsLast(Integer::compareTo));
                break;
            case "cardType":
                comparator = Comparator.comparing(Card::getCardType, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
                break;
            case "cardName":
            default:
                comparator = Comparator.comparing(Card::getCardName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
                break;
        }
        if (descending) {
            comparator = comparator.reversed();
        }
        cards.sort(comparator);
    }

    /**
     * Rebuilds the active search filter query string without paging or sorting parameters
     * so pagination links and sort headers preserve every user filter cleanly.
     *
     * @param req the incoming {@link HttpServletRequest} containing the active filter parameters
     * @return a URL-encoded query string of active non-paging filter parameters
     */
    private String buildBaseFilterQuery(HttpServletRequest req) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String[]> entry : req.getParameterMap().entrySet()) {
            String key = entry.getKey();
            if (PAGING_PARAMS.contains(key)) {
                continue;
            }
            for (String val : entry.getValue()) {
                if (sb.length() > 0) {
                    sb.append('&');
                }
                sb.append(URLEncoder.encode(key, StandardCharsets.UTF_8))
                        .append('=')
                        .append(URLEncoder.encode(val != null ? val : "", StandardCharsets.UTF_8));
            }
        }
        return sb.toString();
    }

    /**
     * Parses a raw string parameter into an integer, returning {@code defaultValue} if the
     * input is {@code null}, blank, or not a valid integer.
     *
     * @param raw          the raw string parameter to parse
     * @param defaultValue the fallback value to return when parsing fails
     * @return the parsed integer value, or {@code defaultValue} if invalid
     */
    private int parseIntOrDefault(String raw, int defaultValue) {
        if (raw == null || raw.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Deserializes a Jackson {@link JsonNode} array of Scryfall card objects into a
     * {@link List} of {@link Printing} POJOs. Returns an empty list if the input node
     * is {@code null} or if a JSON deserialization error occurs.
     *
     * @param dataArrayNode the Jackson {@link JsonNode} array containing Scryfall card JSON objects
     * @return a {@link List} of mapped {@link Printing} instances, or an empty list on null/failure
     */
    private List<Printing> convertDataNodeToPrintingList(JsonNode dataArrayNode) {
        if (dataArrayNode == null) {
            return new ArrayList<>();
        }
        try {
            return mapper.readValue(dataArrayNode.traverse(), new TypeReference<>() {});
        } catch (Exception e) {
            logger.error("Failed mapping data node tokens to Printing POJO collection: {}", e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * Converts a list of deserialized Scryfall {@link Printing} POJOs into application
     * {@link Card} entities for display and collection import.
     *
     * @param printings     the list of deserialized Scryfall {@link Printing} objects
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall used for {@code card_faces} fallbacks
     * @return a {@link List} of populated {@link Card} entities, or an empty list if {@code printings} is {@code null}
     */
    private List<Card> convertPrintingListToCardList(List<Printing> printings, JsonNode dataArrayNode) {
        List<Card> cardList = new ArrayList<>();
        if (printings != null) {
            for (Printing printing : printings) {
                cardList.add(mapPrintingToCard(printings, printing, dataArrayNode));
            }
        }
        return cardList;
    }

    /**
     * Maps a single Scryfall {@link Printing} POJO (and its optional {@code card_faces} fallback JSON)
     * into an application {@link Card} entity.
     *
     * @param printings     the full list of deserialized Scryfall {@link Printing} objects
     * @param printing      the specific {@link Printing} to map
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall
     * @return a populated {@link Card} entity
     */
    private Card mapPrintingToCard(List<Printing> printings, Printing printing, JsonNode dataArrayNode) {
        String cleanName = sanitizeCardName(printing);
        Integer cmcValue = sanitizeCmcValue(printings, printing, dataArrayNode);
        String cleanTypeLine = sanitizeTypeLine(printing);
        String imageUrl = retrieveImageUrl(printings, printing, dataArrayNode);

        Card card = new Card(cleanName, cmcValue, cleanTypeLine, 1);
        card.setImageUrl(imageUrl);
        card.setScryfallUuid(printing.getId());
        card.setCardRarity(printing.getRarity());
        card.setCardSetCode(printing.getSet());
        card.setCardSetType(printing.getSetType());
        card.setCardLayout(printing.getLayout());
        card.setCardIsVariation(printing.isVariation());
        card.setCardOracleRulesText(retrieveOracleText(printings, printing, dataArrayNode));
        card.setCardLanguage(printing.getLang() != null ? printing.getLang() : "en");
        card.setIllustrationId(retrieveIllustrationId(printings, printing, dataArrayNode));
        card.setScryfallOracleId(printing.getOracleId());
        if (printing.getLegalities() != null) {
            card.setLegalities(new HashMap<>(printing.getLegalities()));
        }
        return card;
    }

    /**
     * Retrieves the non-empty {@code card_faces} JSON array for a multi-faced {@link Printing},
     * or returns {@code null} if the printing is single-faced or raw face data is unavailable.
     *
     * @param printings     the full list of deserialized Scryfall {@link Printing} objects
     * @param printing      the specific {@link Printing} whose faces are being looked up
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall
     * @return a non-empty {@code card_faces} array {@link JsonNode}, or {@code null} if absent
     */
    private JsonNode getCardFaces(List<Printing> printings, Printing printing, JsonNode dataArrayNode) {
        if (dataArrayNode == null || printings == null) {
            return null;
        }
        int index = printings.indexOf(printing);
        if (index < 0 || index >= dataArrayNode.size()) {
            return null;
        }
        JsonNode rawPrintingNode = dataArrayNode.get(index);
        if (rawPrintingNode == null || !rawPrintingNode.has("card_faces")) {
            return null;
        }
        JsonNode cardFaces = rawPrintingNode.path("card_faces");
        return (cardFaces.isArray() && !cardFaces.isEmpty()) ? cardFaces : null;
    }

    /**
     * Extracts a non-empty card name from a Scryfall {@link Printing}, substituting
     * {@code "Unnamed Object / Token"} when the name is {@code null} or blank.
     *
     * @param printing the Scryfall {@link Printing} to extract the name from
     * @return the printing's card name, or {@code "Unnamed Object / Token"} if missing
     */
    private String sanitizeCardName(Printing printing) {
        String cleanName = printing.getName();
        if (cleanName == null || cleanName.trim().isEmpty()) {
            cleanName = "Unnamed Object / Token";
        }
        return cleanName;
    }

    /**
     * Resolves the integer converted mana cost (mana value) for a Scryfall {@link Printing},
     * verifying that the card has a non-empty mana cost before converting {@code printing.getCmc()}.
     * For multi-faced cards where the top-level {@code manaCost} is {@code null}, inspects the
     * first face in the corresponding raw {@code card_faces} JSON array as a fallback.
     *
     * @param printings     the full list of deserialized Scryfall {@link Printing} objects
     * @param printing      the specific {@link Printing} whose mana value is being resolved
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall
     * @return the integer mana value if the card has a mana cost and numeric CMC; {@code null} otherwise
     */
    private Integer sanitizeCmcValue(List<Printing> printings, Printing printing, JsonNode dataArrayNode) {
        String rawCost = printing.getManaCost();
        if (rawCost == null) {
            JsonNode cardFaces = getCardFaces(printings, printing, dataArrayNode);
            if (cardFaces != null) {
                rawCost = cardFaces.get(0).path("mana_cost").asText(null);
            }
        }
        if (rawCost != null && !rawCost.isEmpty() && printing.getCmc() instanceof Number) {
            return ((Number) printing.getCmc()).intValue();
        }
        return null;
    }

    /**
     * Normalizes the type line from a Scryfall {@link Printing} by replacing em dashes
     * ({@code —}) with standard hyphens ({@code -}), or defaulting to {@code "Token"}
     * when the type line is {@code null}.
     *
     * @param printing the Scryfall {@link Printing} whose type line is being normalized
     * @return the normalized type line string, or {@code "Token"} if absent
     */
    private String sanitizeTypeLine(Printing printing) {
        String cleanTypeLine = printing.getTypeLine();
        if (cleanTypeLine != null) {
            return cleanTypeLine.replace("—", "-");
        }
        return "Token";
    }

    /**
     * Resolves the normal-sized card image URI for a Scryfall {@link Printing}, falling back
     * to the first face's {@code image_uris.normal} in the raw {@code card_faces} JSON array
     * for multi-faced cards when top-level {@code imageUris} is absent. Defaults to
     * {@code "https://scryfall.io"} if no image URI can be found.
     *
     * @param printings     the full list of deserialized Scryfall {@link Printing} objects
     * @param printing      the specific {@link Printing} whose image URI is being resolved
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall
     * @return the resolved normal image URL string, or {@code "https://scryfall.io"} as a fallback
     */
    private String retrieveImageUrl(List<Printing> printings, Printing printing, JsonNode dataArrayNode) {
        String imageUrl = null;
        if (printing.getImageUris() != null) {
            imageUrl = printing.getImageUris().getNormal();
        } else {
            JsonNode cardFaces = getCardFaces(printings, printing, dataArrayNode);
            if (cardFaces != null) {
                imageUrl = cardFaces.get(0).path("image_uris").path("normal").asText(null);
            }
        }
        return (imageUrl != null) ? imageUrl : "https://scryfall.io";
    }

    /**
     * Resolves the Oracle rules text for a Scryfall {@link Printing}. When top-level
     * {@code oracleText} is absent (such as on multi-faced cards), inspects the corresponding
     * raw {@code card_faces} JSON array in {@code dataArrayNode} and joins all non-empty face
     * rules texts with {@code "\n//\n"}.
     *
     * @param printings     the full list of deserialized Scryfall {@link Printing} objects
     * @param printing      the specific {@link Printing} whose Oracle rules text is being resolved
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall
     * @return the resolved Oracle rules text string, or {@code null} if none is present
     */
    private String retrieveOracleText(List<Printing> printings, Printing printing, JsonNode dataArrayNode) {
        if (printing.getOracleText() != null) {
            return printing.getOracleText();
        }
        JsonNode cardFaces = getCardFaces(printings, printing, dataArrayNode);
        if (cardFaces == null) {
            return null;
        }
        List<String> faceTexts = new ArrayList<>();
        for (JsonNode face : cardFaces) {
            String faceText = face.path("oracle_text").asText(null);
            if (faceText != null && !faceText.isEmpty()) {
                faceTexts.add(faceText);
            }
        }
        return faceTexts.isEmpty() ? null : String.join("\n//\n", faceTexts);
    }

    /**
     * Resolves the illustration ID for a Scryfall {@link Printing}. When top-level
     * {@code illustrationId} is absent (such as on multi-faced cards), inspects the
     * first face in the corresponding raw {@code card_faces} JSON array as a fallback.
     *
     * @param printings     the full list of deserialized Scryfall {@link Printing} objects
     * @param printing      the specific {@link Printing} whose illustration ID is being resolved
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall
     * @return the resolved illustration ID string, or {@code null} if none is present
     */
    private String retrieveIllustrationId(List<Printing> printings, Printing printing, JsonNode dataArrayNode) {
        if (printing.getIllustrationId() != null) {
            return printing.getIllustrationId();
        }
        JsonNode cardFaces = getCardFaces(printings, printing, dataArrayNode);
        if (cardFaces != null) {
            return cardFaces.get(0).path("illustration_id").asText(null);
        }
        return null;
    }


}
