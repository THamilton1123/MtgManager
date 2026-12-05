package com.magMan.controller;

import com.magMan.entity.Card;
import com.magMan.persistence.CollectionDao;
import com.magMan.persistence.GenericDao;
import com.magMan.scryfall.ScryfallSearchCriteria;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/**
 * A simple servlet to browse a MTG card collection.
 * @author thamilton12
 */
@WebServlet(
        urlPatterns = {"/searchCard"}
)
public class SearchCard extends HttpServlet {

    private static final String ATTR_CARDS = "cards";
    private final Logger logger = LogManager.getLogger(this.getClass());

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String cardOwnerId = (String) req.getSession().getAttribute("cardOwnerId");
            if (cardOwnerId == null || cardOwnerId.isEmpty()) {
                resp.sendRedirect("logIn");
                return;
            }

            GenericDao<Card> cardDao = new GenericDao<>(Card.class);
            CollectionDao collectionDao = new CollectionDao();

            String submitAction = req.getParameter("submit");
            if ("search".equals(submitAction)) {
                ScryfallSearchCriteria criteria = ScryfallSearchCriteria.buildCriteriaFromRequest(req);
                req.setAttribute(ATTR_CARDS, collectionDao.searchCollection(cardOwnerId, criteria));
            } else if ("update".equals(submitAction)) {
                req.setAttribute(ATTR_CARDS, cardDao.getByPropertiesEqual(
                        Map.of("ownerId", cardOwnerId, "scryfallUuid", req.getParameter("searchTerm"))
                ));
            } else if ("viewAllCollection".equals(submitAction)) {
                req.setAttribute(ATTR_CARDS, cardDao.getByPropertyEqual("ownerId", cardOwnerId));
            }
            req.setAttribute("searchLocation", "Your Collection");

            RequestDispatcher dispatcher = req.getRequestDispatcher("/results.jsp");
            dispatcher.forward(req, resp);
        } catch (ServletException | IOException e) {
            logger.error("Error processing collection search request: {}", e.getMessage(), e);
        }
    }
}
