package com.magMan.controller;

import com.magMan.entity.Card;
import com.magMan.entity.User;
import com.magMan.persistence.GenericDao;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * A simple servlet to add/remove cards to/from an MTG card collection.
 * @author thamilton12
 */
@WebServlet(
        urlPatterns = {"/UpdateCollection"}
)
public class UpdateCollection extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = (User) req.getSession().getAttribute("user");
        if (currentUser == null) {
            resp.sendRedirect("logIn");
            return;
        }

        String action = req.getParameter("action");
        String scryfallUuid = req.getParameter("scryfallUuid");
        int quantity = Integer.parseInt(req.getParameter("quantity"));
        if (quantity <= 0) {
            resp.sendRedirect("searchCard?searchTerm=" + URLEncoder.encode(scryfallUuid, StandardCharsets.UTF_8) + "&submit=update");
            return;
        }
        GenericDao<Card> cardDao = new GenericDao<>(Card.class);

        if ("add".equals(action)) {
            addCard(req, cardDao, scryfallUuid, quantity, currentUser);
        } else if ("remove".equals(action)) {
            removeCard(req, cardDao, quantity, currentUser);
        }

        String encodedScryfallUuid = URLEncoder.encode(scryfallUuid, StandardCharsets.UTF_8);
        resp.sendRedirect("searchCard?searchTerm=" + encodedScryfallUuid + "&submit=update");
    }

    /**
     * Logic for adding the user's selected card, by the user's entered quantity, to their collection.
     *
     * @param req          the http request
     * @param cardDao      the card data access object
     * @param scryfallUuid the uuid assigned by ScryFall to the user's selected card
     * @param quantity     the quantity of the user's selected card that the user has chosen to add
     * @param currentUser  the authenticated {@link User} entity from the session
     */
    private void addCard(HttpServletRequest req, GenericDao<Card> cardDao, String scryfallUuid, int quantity, User currentUser) {
        List<Card> existingCards = cardDao.getByPropertiesEqual(
                Map.of("user", currentUser, "scryfallUuid", scryfallUuid)
        );
        if (!existingCards.isEmpty()) {
            Card existingCard = existingCards.get(0);
            existingCard.setCardQuantity(existingCard.getCardQuantity() + quantity);
            cardDao.update(existingCard);
            return;
        }

        Card newCard = buildNewCardFromRequest(req, scryfallUuid, quantity, currentUser);
        cardDao.insert(newCard);
    }

    /**
     * Constructs and populates a new {@link Card} entity from incoming request parameters.
     *
     * @param req          the incoming {@link HttpServletRequest} containing card metadata fields
     * @param scryfallUuid the unique Scryfall printing UUID
     * @param quantity     the initial card quantity to store
     * @param currentUser  the authenticated {@link User} owning the card
     * @return a populated {@link Card} entity ready for persistence
     */
    private Card buildNewCardFromRequest(HttpServletRequest req, String scryfallUuid, int quantity, User currentUser) {
        String cardName = req.getParameter("cardName");
        String cardType = req.getParameter("cardType");
        String rawCmc = req.getParameter("cardCmc");
        Integer cardCmc = (rawCmc != null && !rawCmc.trim().isEmpty())
                ? Integer.parseInt(rawCmc.trim())
                : null;

        Card newCard = new Card(cardName, cardCmc, cardType, quantity);
        newCard.setScryfallUuid(scryfallUuid);
        newCard.setUser(currentUser);
        newCard.setImageUrl(req.getParameter("imageUrl"));
        newCard.setCardRarity(req.getParameter("cardRarity"));
        newCard.setCardSetCode(req.getParameter("cardSetCode"));
        newCard.setCardSetType(req.getParameter("cardSetType"));
        newCard.setCardLayout(req.getParameter("cardLayout"));
        newCard.setCardIsVariation(Boolean.parseBoolean(req.getParameter("cardIsVariation")));
        newCard.setCardOracleRulesText(req.getParameter("cardOracleRulesText"));
        newCard.setIllustrationId(req.getParameter("illustrationId"));
        newCard.setScryfallOracleId(req.getParameter("scryfallOracleId"));

        String lang = req.getParameter("cardLanguage");
        newCard.setCardLanguage(lang != null && !lang.isEmpty() ? lang : "en");

        populateCardLegalities(newCard, req.getParameter("cardLegalities"));
        return newCard;
    }

    /**
     * Parses a comma-separated {@code format:status} string and populates {@code card}'s legalities map.
     *
     * @param card          the {@link Card} entity whose legalities map should be populated
     * @param rawLegalities the raw comma-delimited legalities parameter (may be null or blank)
     */
    private void populateCardLegalities(Card card, String rawLegalities) {
        if (rawLegalities == null || rawLegalities.trim().isEmpty()) {
            return;
        }
        for (String pair : rawLegalities.split(",")) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2 && !kv[0].trim().isEmpty() && !kv[1].trim().isEmpty()) {
                card.getLegalities().put(kv[0].trim().toLowerCase(), kv[1].trim().toLowerCase());
            }
        }
    }

    /**
     * Logic for removing the user's selected card, by the user's entered quantity, from their collection
     * @param req         the http request
     * @param cardDao     the card data access object
     * @param quantity    the quantity of the user's selected card that the user has chosen to remove
     * @param currentUser the authenticated {@link User} entity from the session
     */
    private void removeCard(HttpServletRequest req, GenericDao<Card> cardDao, int quantity, User currentUser) {
        int cardId = Integer.parseInt(req.getParameter("cardId"));
        Card existingCard = cardDao.getById(cardId);

        if (existingCard != null && currentUser.equals(existingCard.getUser())) {
            int remainingQuantity = existingCard.getCardQuantity() - quantity;
            if (remainingQuantity > 0) {
                existingCard.setCardQuantity(remainingQuantity);
                cardDao.update(existingCard);
            } else {
                cardDao.delete(existingCard);
            }
        }
    }
}
