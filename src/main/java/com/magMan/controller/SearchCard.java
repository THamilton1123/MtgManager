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
    private static final String PARAM_PAGE_SIZE = "pageSize";
    private static final String PARAM_SORT_FIELD = "sortField";
    private static final String PARAM_SORT_DIR = "sortDir";
    private static final Set<String> PAGING_PARAMS = Set.of("page", PARAM_PAGE_SIZE, PARAM_SORT_FIELD, PARAM_SORT_DIR);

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
                handlePaginatedSearch(req, currentUser);
            } else if ("update".equals(submitAction)) {
                handleUpdatedCardView(req, currentUser);
            }
            req.setAttribute("searchLocation", "Your Collection");

            RequestDispatcher dispatcher = req.getRequestDispatcher("/results.jsp");
            dispatcher.forward(req, resp);
        } catch (ServletException | IOException e) {
            logger.error("Error processing collection search request: {}", e.getMessage(), e);
        }
    }

    /**
     * Parses pagination and sorting parameters, executes a paginated search against the
     * authenticated user's collection, and populates the corresponding request attributes.
     *
     * @param req         the incoming {@link HttpServletRequest} containing search and paging parameters
     * @param currentUser the authenticated {@link User} entity from the session
     */
    private void handlePaginatedSearch(HttpServletRequest req, User currentUser) {
        int page = Math.max(1, parseIntOrDefault(req.getParameter("page"), 1));
        int rawSize = parseIntOrDefault(req.getParameter(PARAM_PAGE_SIZE), DEFAULT_PAGE_SIZE);
        int pageSize = ALLOWED_PAGE_SIZES.contains(rawSize) ? rawSize : DEFAULT_PAGE_SIZE;

        String sortField = isPresent(req.getParameter(PARAM_SORT_FIELD))
                ? req.getParameter(PARAM_SORT_FIELD).trim()
                : "cardName";
        String sortDir = "desc".equalsIgnoreCase(req.getParameter(PARAM_SORT_DIR)) ? "desc" : "asc";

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
        req.setAttribute(PARAM_PAGE_SIZE, pageSize);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute(PARAM_SORT_FIELD, sortField);
        req.setAttribute(PARAM_SORT_DIR, sortDir);
        req.setAttribute("isPaginated", true);
        req.setAttribute("pagingServlet", "searchCard");
        req.setAttribute("baseFilterQuery", buildBaseFilterQuery(req));
    }

    /**
     * Loads the updated card record(s) matching the requested Scryfall UUID in the user's
     * collection and sets request attributes for single-card post-update display.
     *
     * @param req         the incoming {@link HttpServletRequest} containing the {@code searchTerm} UUID
     * @param currentUser the authenticated {@link User} entity from the session
     */
    private void handleUpdatedCardView(HttpServletRequest req, User currentUser) {
        GenericDao<Card> cardDao = new GenericDao<>(Card.class);
        List<Card> updatedCards = cardDao.getByPropertiesEqual(
                Map.of("user", currentUser, "scryfallUuid", req.getParameter("searchTerm"))
        );
        req.setAttribute(ATTR_CARDS, updatedCards);
        req.setAttribute("totalCardsCount", (long) updatedCards.size());
        req.setAttribute("isPaginated", false);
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
        if (!isPresent(raw)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Checks whether a {@link String} is non-null and contains at least one non-whitespace character.
     *
     * @param val the {@link String} to inspect
     * @return {@code true} if {@code value} is not {@code null} and not blank; {@code false} otherwise
     */
    private boolean isPresent(String val) {
        return val != null && !val.trim().isEmpty();
    }
}