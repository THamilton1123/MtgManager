package com.magMan.controller;

import com.magMan.entity.Card;
import com.magMan.entity.User;
import com.magMan.persistence.CollectionService;
import com.magMan.persistence.GenericDao;
import com.magMan.persistence.PaginatedResult;
import com.magMan.scryfall.SearchCriteria;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.servlet.RequestDispatcher;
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
import java.util.Set;

/**
 * Servlet to browse and search a user's MTG card collection with server-side JSP pagination.
 * @author thamilton12
 */
@WebServlet(
        urlPatterns = {"/searchCard"}
)
public class SearchCard extends HttpServlet {

    private static final String ATTR_CARDS = "cards";
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<Integer> ALLOWED_PAGE_SIZES = Set.of(10, 25, 50, 100);
    private static final Set<String> PAGING_PARAMS = Set.of("page", "pageSize", "sortField", "sortDir");

    private final Logger logger = LogManager.getLogger(this.getClass());

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            User currentUser = (User) req.getSession().getAttribute("user");
            if (currentUser == null) {
                resp.sendRedirect("logIn");
                return;
            }

            String submitAction = req.getParameter("submit");
            if ("search".equals(submitAction)) {
                int page = Math.max(1, parseIntOrDefault(req.getParameter("page"), 1));
                int rawSize = parseIntOrDefault(req.getParameter("pageSize"), DEFAULT_PAGE_SIZE);
                int pageSize = ALLOWED_PAGE_SIZES.contains(rawSize) ? rawSize : DEFAULT_PAGE_SIZE;

                String sortField = isPresent(req.getParameter("sortField"))
                        ? req.getParameter("sortField").trim()
                        : "cardName";
                String sortDir = "desc".equalsIgnoreCase(req.getParameter("sortDir")) ? "desc" : "asc";

                SearchCriteria criteria = SearchCriteria.buildCriteriaFromRequest(req);
                CollectionService collectionService = new CollectionService();

                int offset = (page - 1) * pageSize;
                PaginatedResult<Card> pageResult = collectionService.searchCollectionPaginated(
                        currentUser.getCognitoSub(), criteria, offset, pageSize, sortField, sortDir
                );

                long totalCount = pageResult.getTotalCount();
                int totalPages = (int) Math.max(1, Math.ceil((double) totalCount / pageSize));
                if (page > totalPages) {
                    page = totalPages;
                }

                req.setAttribute(ATTR_CARDS, pageResult.getItems());
                req.setAttribute("totalCardsCount", totalCount);
                req.setAttribute("currentPage", page);
                req.setAttribute("pageSize", pageSize);
                req.setAttribute("totalPages", totalPages);
                req.setAttribute("sortField", sortField);
                req.setAttribute("sortDir", sortDir);
                req.setAttribute("isCollectionPaginated", true);
                req.setAttribute("baseFilterQuery", buildBaseFilterQuery(req));
            } else if ("update".equals(submitAction)) {
                GenericDao<Card> cardDao = new GenericDao<>(Card.class);
                List<Card> updatedCards = cardDao.getByPropertiesEqual(
                        Map.of("user", currentUser, "scryfallUuid", req.getParameter("searchTerm"))
                );
                req.setAttribute(ATTR_CARDS, updatedCards);
                req.setAttribute("totalCardsCount", (long) updatedCards.size());
                req.setAttribute("isCollectionPaginated", false);
            }
            req.setAttribute("searchLocation", "Your Collection");

            RequestDispatcher dispatcher = req.getRequestDispatcher("/results.jsp");
            dispatcher.forward(req, resp);
        } catch (ServletException | IOException e) {
            logger.error("Error processing collection search request: {}", e.getMessage(), e);
        }
    }

    /**
     * Rebuilds the active search filter query string without paging/sorting parameters
     * so pagination links and sort headers preserve every user filter cleanly.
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

    private int parseIntOrDefault(String raw, int defaultValue) {
        if (!isPresent(raw)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private boolean isPresent(String val) {
        return val != null && !val.trim().isEmpty();
    }
}