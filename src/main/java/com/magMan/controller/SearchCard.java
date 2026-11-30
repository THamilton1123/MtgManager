package com.magMan.controller;

import com.magMan.entity.Card;
import com.magMan.persistence.GenericDao;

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
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String cardOwnerId = (String) req.getSession().getAttribute("cardOwnerId");
        if (cardOwnerId == null || cardOwnerId.isEmpty()) {
            resp.sendRedirect("logIn");
            return;
        }

        GenericDao<Card> cardDao = new GenericDao<>(Card.class);

        if ("search".equals(req.getParameter("submit"))) {
            String searchName = req.getParameter("searchName");
            if ("true".equals(req.getParameter("exactName"))) {
                req.setAttribute("cards", cardDao.getByPropertiesEqual(
                        Map.of("ownerId", cardOwnerId, "cardName", searchName)
                ));
            } else {
                req.setAttribute("cards", cardDao.getByPropertiesEqualAndLike(
                        Map.of("ownerId", cardOwnerId),
                        Map.of("cardName", searchName != null ? searchName : "")
                ));
            }
        } else if ("update".equals(req.getParameter("submit"))) {
            req.setAttribute("cards", cardDao.getByPropertiesEqual(
                    Map.of("ownerId", cardOwnerId, "scryfallUuid", req.getParameter("searchTerm"))
            ));
        } else if ("viewAllCollection".equals(req.getParameter("submit"))) {
            req.setAttribute("cards", cardDao.getByPropertyEqual("ownerId", cardOwnerId));
        }
        req.setAttribute("searchLocation", "Your Collection");

        RequestDispatcher dispatcher = req.getRequestDispatcher("/results.jsp");
        dispatcher.forward(req, resp);
    }
}
