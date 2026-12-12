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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * A simple servlet to browse an MTG card collection.
 * @author thamilton12
 */

@WebServlet(
        urlPatterns = {"/searchScryfall"}
)

public class SearchScryfall extends HttpServlet {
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
        JsonNode dataArrayNode = null;

        if ("search".equals(submitAction)) {
            SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);
            if (scryfallDao.buildQueryString(criteria).isEmpty()) {
                resp.sendRedirect("index.jsp");
                return;
            }
            dataArrayNode = scryfallDao.searchScryfall(criteria);

        } else if ("searchByUuid".equals(submitAction)) {
            String uuid = req.getParameter("scryfallUuid");
            if (uuid == null ||  uuid.trim().isEmpty()) {
                resp.sendRedirect("index.jsp");
                return;
            }
            dataArrayNode = scryfallDao.getPrintingByUuid(uuid);
        }

        List<Printing> returnedPrintings = convertDataNodeToPrintingList(dataArrayNode);
        List<Card> returnedCards = convertPrintingListToCardList(returnedPrintings, dataArrayNode);

        req.setAttribute("cards", returnedCards);
        req.setAttribute("searchLocation", "Scryfall");

        RequestDispatcher dispatcher = req.getRequestDispatcher("/results.jsp");
        dispatcher.forward(req, resp);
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
     * {@link Card} entities for display and collection import. Sanitizes and extracts
     * card attributes (name, mana value, type line, image URI, Oracle rules text,
     * illustration ID, and format legalities), falling back to raw {@code card_faces}
     * JSON nodes in {@code dataArrayNode} for multi-faced cards when top-level fields
     * are absent.
     *
     * @param printings     the list of deserialized Scryfall {@link Printing} objects
     * @param dataArrayNode the corresponding raw Jackson {@link JsonNode} array from Scryfall used for {@code card_faces} fallbacks
     * @return a {@link List} of populated {@link Card} entities, or an empty list if {@code printings} is {@code null}
     */
    private List<Card> convertPrintingListToCardList(List<Printing> printings, JsonNode dataArrayNode) {
        List<Card> cardList = new ArrayList<>();
        if (printings != null) {
            for (Printing printing : printings) {
                String cleanName = sanitizeCardName(printing);
                Integer cmcValue = sanitizeCmcValue(printings, printing, dataArrayNode);
                String cleanTypeLine = sanitizeTypeLine(printing);
                String imageUrl = retrieveImageUrl(printings, printing, dataArrayNode);
                String scryfallUuid = printing.getId();

                Card card = new Card(cleanName, cmcValue, cleanTypeLine, 1);
                card.setImageUrl(imageUrl);
                card.setScryfallUuid(scryfallUuid);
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

                cardList.add(card);
            }
        }
        return cardList;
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
        Integer cmcValue = null;
        String rawCost = printing.getManaCost();
        if (rawCost == null && dataArrayNode != null && printings != null) {
            int index = printings.indexOf(printing);
            if (index >= 0 && index < dataArrayNode.size()) {
                JsonNode rawPrintingNode = dataArrayNode.get(index);
                if (rawPrintingNode != null && rawPrintingNode.has("card_faces")) {
                    JsonNode cardFaces = rawPrintingNode.path("card_faces");
                    if (cardFaces.isArray() && !cardFaces.isEmpty()) {
                        rawCost = cardFaces.get(0).path("mana_cost").asText(null);
                    }
                }
            }
        }
        if (rawCost != null && !rawCost.isEmpty()) {
            if (printing.getCmc() instanceof Number) {
                cmcValue = ((Number) printing.getCmc()).intValue();
            }
        }
        return cmcValue;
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
            cleanTypeLine = cleanTypeLine.replace("—", "-");
        } else {
            cleanTypeLine = "Token";
        }
        return cleanTypeLine;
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
        } else if (dataArrayNode != null && printings != null) {
            try {
                int index = printings.indexOf(printing);
                if (index >= 0 && index < dataArrayNode.size()) {
                    JsonNode rawPrintingNode = dataArrayNode.get(index);
                    if (rawPrintingNode != null && rawPrintingNode.has("card_faces")) {
                        JsonNode cardFaces = rawPrintingNode.path("card_faces");
                        if (cardFaces.isArray() && !cardFaces.isEmpty()) {
                            imageUrl = cardFaces.get(0).path("image_uris").path("normal").asText(null);
                        }
                    }
                }
            } catch (Exception e) {
                logger.error("Failed to extract card face image URL from Scryfall data for Printing UUID: {} ({})",
                        printing.getId(), printing.getName(), e);
            }
        }
        if (imageUrl == null) {
            imageUrl = "https://scryfall.io";
        }
        return imageUrl;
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
        if (dataArrayNode != null && printings != null) {
            int index = printings.indexOf(printing);
            if (index >= 0 && index < dataArrayNode.size()) {
                JsonNode rawPrintingNode = dataArrayNode.get(index);
                if (rawPrintingNode != null && rawPrintingNode.has("card_faces")) {
                    JsonNode cardFaces = rawPrintingNode.path("card_faces");
                    if (cardFaces.isArray() && !cardFaces.isEmpty()) {
                        List<String> faceTexts = new ArrayList<>();
                        for (JsonNode face : cardFaces) {
                            String faceText = face.path("oracle_text").asText(null);
                            if (faceText != null && !faceText.isEmpty()) {
                                faceTexts.add(faceText);
                            }
                        }
                        if (!faceTexts.isEmpty()) {
                            return String.join("\n//\n", faceTexts);
                        }
                    }
                }
            }
        }
        return null;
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
        if (dataArrayNode != null && printings != null) {
            int index = printings.indexOf(printing);
            if (index >= 0 && index < dataArrayNode.size()) {
                JsonNode rawPrintingNode = dataArrayNode.get(index);
                if (rawPrintingNode != null && rawPrintingNode.has("card_faces")) {
                    JsonNode cardFaces = rawPrintingNode.path("card_faces");
                    if (cardFaces.isArray() && !cardFaces.isEmpty()) {
                        return cardFaces.get(0).path("illustration_id").asText(null);
                    }
                }
            }
        }
        return null;
    }


}
