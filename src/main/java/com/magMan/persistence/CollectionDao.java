package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.scryfall.SearchCriteria;
import com.magMan.scryfall.SearchFilterTerm;
import jakarta.persistence.criteria.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Session;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Data Access Object for querying a user's MTG card collection using dynamic filter criteria.
 *
 * @author thamilton12
 */
public class CollectionDao {

    private static final String FIELD_CARD_NAME = "cardName";
    private static final Set<String> EXTRA_SET_TYPES = Set.of("token", "memorabilia", "minigame");
    private static final Set<String> EXTRA_LAYOUTS = Set.of("token", "double_faced_token", "emblem", "art_series");
    private static final Set<String> SORTABLE_COLUMNS = Set.of(
            "id", "scryfallUuid", "cardName", "cardCmc", "cardType", "cardQuantity"
    );

    private final Logger logger = LogManager.getLogger(this.getClass());

    /**
     * Searches a user's collection in MySQL using the same SearchCriteria model
     * populated from index.jsp.
     *
     * @param ownerId  the unique Cognito/owner ID of the logged-in user
     * @param criteria the parsed search criteria from the HTTP request
     * @return matching cards in the user's collection, ordered by card name
     */
    public List<Card> searchCollection(String ownerId, SearchCriteria criteria) {
        if (!isPresent(ownerId)) {
            return new ArrayList<>();
        }

        SearchCriteria activeCriteria = (criteria != null) ? criteria : new SearchCriteria();

        try (Session session = SessionFactoryProvider.getSessionFactory().openSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<Card> query = builder.createQuery(Card.class);
            Root<Card> root = query.from(Card.class);

            List<Predicate> predicates = buildPredicates(builder, query, root, ownerId.trim(), activeCriteria);

            query.select(root)
                    .where(builder.and(predicates.toArray(new Predicate[0])))
                    .orderBy(builder.asc(root.get(FIELD_CARD_NAME)));

            List<Card> results = session.createQuery(query).getResultList();
            logger.debug("Collection search returned {} raw rows for owner {}", results.size(), ownerId);

            return applyUniqueMode(results, activeCriteria.getUniqueMode());
        }
    }

    /**
     * Searches a user's collection with server-side pagination, sorting, and unique deduplication.
     *
     * @param ownerId   the unique Cognito/owner ID of the logged-in user
     * @param criteria  the parsed search criteria from the HTTP request
     * @param offset    0-based starting row index (SQL OFFSET)
     * @param limit     maximum number of records to return (SQL LIMIT); <= 0 defaults to 25
     * @param sortField entity property name to sort by (defaults to "cardName")
     * @param sortDir   sort direction ("asc" or "desc", defaults to "asc")
     * @return a PaginatedCollectionResult containing the requested page and total match count
     */
    public PaginatedCollectionResult searchCollectionPaginated(String ownerId,
                                                               SearchCriteria criteria,
                                                               int offset,
                                                               int limit,
                                                               String sortField,
                                                               String sortDir) {
        if (!isPresent(ownerId)) {
            return new PaginatedCollectionResult(new ArrayList<>(), 0L);
        }

        SearchCriteria activeCriteria = (criteria != null) ? criteria : new SearchCriteria();
        int safeOffset = Math.max(0, offset);
        int safeLimit = (limit > 0) ? limit : 25;
        String safeSortField = (isPresent(sortField) && SORTABLE_COLUMNS.contains(sortField.trim()))
                ? sortField.trim()
                : FIELD_CARD_NAME;
        boolean descending = "desc".equalsIgnoreCase(sortDir);
        String mode = isPresent(activeCriteria.getUniqueMode())
                ? activeCriteria.getUniqueMode().trim().toLowerCase()
                : "cards";

        try (Session session = SessionFactoryProvider.getSessionFactory().openSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();

            if ("prints".equals(mode)) {
                return executePrintsPaginatedQuery(session, builder, ownerId.trim(),
                        activeCriteria, safeOffset, safeLimit, safeSortField, descending);
            }
            return executeGroupedPaginatedQuery(session, builder, ownerId.trim(),
                    activeCriteria, mode, safeOffset, safeLimit, safeSortField, descending);
        }
    }

    /**
     * Executes a two-step SQL count and paginated entity query for "prints" unique mode,
     * where every matching row in the cards table represents a distinct printing.
     *
     * @param session    the active Hibernate Session
     * @param builder    the JPA CriteriaBuilder
     * @param ownerId    the trimmed owner ID of the logged-in user
     * @param criteria   the active SearchCriteria filters
     * @param offset     0-based starting row index (SQL OFFSET)
     * @param limit      maximum number of rows to fetch (SQL LIMIT)
     * @param sortField  validated Card entity property name to order by
     * @param descending true to sort descending, false for ascending
     * @return a PaginatedCollectionResult containing the requested page of printings and total count
     */
    private PaginatedCollectionResult executePrintsPaginatedQuery(Session session,
                                                                  CriteriaBuilder builder,
                                                                  String ownerId,
                                                                  SearchCriteria criteria,
                                                                  int offset,
                                                                  int limit,
                                                                  String sortField,
                                                                  boolean descending) {
        // 1. Total count query
        CriteriaQuery<Long> countQuery = builder.createQuery(Long.class);
        Root<Card> countRoot = countQuery.from(Card.class);
        List<Predicate> countPredicates = buildPredicates(builder, countQuery, countRoot, ownerId, criteria);
        countQuery.select(builder.count(countRoot))
                .where(builder.and(countPredicates.toArray(new Predicate[0])));
        long totalCount = session.createQuery(countQuery).getSingleResult();

        if (totalCount == 0 || offset >= totalCount) {
            return new PaginatedCollectionResult(new ArrayList<>(), totalCount);
        }

        // 2. Paginated data query
        CriteriaQuery<Card> dataQuery = builder.createQuery(Card.class);
        Root<Card> dataRoot = dataQuery.from(Card.class);
        List<Predicate> dataPredicates = buildPredicates(builder, dataQuery, dataRoot, ownerId, criteria);

        Order primaryOrder = descending
                ? builder.desc(dataRoot.get(sortField))
                : builder.asc(dataRoot.get(sortField));

        dataQuery.select(dataRoot)
                .where(builder.and(dataPredicates.toArray(new Predicate[0])))
                .orderBy(primaryOrder, builder.asc(dataRoot.get("id")));

        List<Card> pageCards = session.createQuery(dataQuery)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();

        return new PaginatedCollectionResult(pageCards, totalCount);
    }

    /**
     * Executes a grouped SQL count, representative-ID slice query, and entity hydration query
     * for "cards" or "art" unique modes so deduplication happens in SQL prior to pagination.
     *
     * @param session    the active Hibernate Session
     * @param builder    the JPA CriteriaBuilder
     * @param ownerId    the trimmed owner ID of the logged-in user
     * @param criteria   the active SearchCriteria filters
     * @param mode       normalized unique mode ("cards" or "art")
     * @param offset     0-based starting group index (SQL OFFSET)
     * @param limit      maximum number of deduplicated groups to fetch (SQL LIMIT)
     * @param sortField  validated Card entity property name to order by
     * @param descending true to sort descending, false for ascending
     * @return a PaginatedCollectionResult containing the ordered page of deduplicated cards and total count
     */
    private PaginatedCollectionResult executeGroupedPaginatedQuery(Session session,
                                                                   CriteriaBuilder builder,
                                                                   String ownerId,
                                                                   SearchCriteria criteria,
                                                                   String mode,
                                                                   int offset,
                                                                   int limit,
                                                                   String sortField,
                                                                   boolean descending) {
        // 1. Total distinct group count query
        CriteriaQuery<Long> countQuery = builder.createQuery(Long.class);
        Root<Card> countRoot = countQuery.from(Card.class);
        List<Predicate> countPredicates = buildPredicates(builder, countQuery, countRoot, ownerId, criteria);
        Expression<String> countGroupKey = buildUniqueGroupExpression(builder, countRoot, mode);

        countQuery.select(builder.countDistinct(countGroupKey))
                .where(builder.and(countPredicates.toArray(new Predicate[0])));
        long totalCount = session.createQuery(countQuery).getSingleResult();

        if (totalCount == 0 || offset >= totalCount) {
            return new PaginatedCollectionResult(new ArrayList<>(), totalCount);
        }

        // 2. Fetch representative MIN(id) for the active page slice
        CriteriaQuery<Integer> idQuery = builder.createQuery(Integer.class);
        Root<Card> idRoot = idQuery.from(Card.class);
        List<Predicate> idPredicates = buildPredicates(builder, idQuery, idRoot, ownerId, criteria);
        Expression<String> idGroupKey = buildUniqueGroupExpression(builder, idRoot, mode);

        Expression<?> sortAggregate = descending
                ? builder.max(idRoot.get(sortField))
                : builder.min(idRoot.get(sortField));
        Order groupOrder = descending
                ? builder.desc(sortAggregate)
                : builder.asc(sortAggregate);

        idQuery.select(builder.min(idRoot.get("id")))
                .where(builder.and(idPredicates.toArray(new Predicate[0])))
                .groupBy(idGroupKey)
                .orderBy(groupOrder, builder.asc(builder.min(idRoot.get("id"))));

        List<Integer> pageIds = session.createQuery(idQuery)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();

        if (pageIds.isEmpty()) {
            return new PaginatedCollectionResult(new ArrayList<>(), totalCount);
        }

        // 3. Hydrate full Card entities (preserving SQL sort order)
        CriteriaQuery<Card> cardQuery = builder.createQuery(Card.class);
        Root<Card> cardRoot = cardQuery.from(Card.class);
        cardQuery.select(cardRoot).where(cardRoot.get("id").in(pageIds));

        Map<Integer, Card> cardsById = new LinkedHashMap<>();
        for (Card c : session.createQuery(cardQuery).getResultList()) {
            cardsById.put(c.getId(), c);
        }

        List<Card> orderedCards = new ArrayList<>();
        for (Integer id : pageIds) {
            Card match = cardsById.get(id);
            if (match != null) {
                orderedCards.add(match);
            }
        }

        return new PaginatedCollectionResult(orderedCards, totalCount);
    }

    /**
     * Builds the SQL GROUP BY / COUNT(DISTINCT) grouping expression corresponding to
     * the requested unique deduplication mode ("art" by illustration ID, "cards" by Oracle ID).
     *
     * @param builder the JPA CriteriaBuilder
     * @param root    the root Card entity in the query
     * @param mode    normalized unique mode ("cards" or "art")
     * @return a String Criteria Expression representing the deduplication key
     */
    private Expression<String> buildUniqueGroupExpression(CriteriaBuilder builder, Root<Card> root, String mode) {
        if ("art".equals(mode)) {
            Expression<String> nonEmptyIllus = builder.nullif(root.get("illustrationId"), "");
            Expression<String> nonEmptyUuid = builder.nullif(root.get("scryfallUuid"), "");
            return builder.coalesce(
                    nonEmptyIllus,
                    builder.coalesce(nonEmptyUuid, root.get("id").as(String.class))
            );
        }

        Expression<String> nonEmptyOracle = builder.nullif(root.get("scryfallOracleId"), "");
        return builder.coalesce(nonEmptyOracle, builder.lower(root.get(FIELD_CARD_NAME)));
    }

    /**
     * Builds the complete list of JPA Criteria {@link Predicate} filters for querying a user's
     * card collection. Scopes the query to the specified card owner and delegates each active
     * search criterion (name, set, rarity, Oracle rules text, supertypes, card types, subtypes,
     * inclusion toggles, and format legalities) to its respective predicate builder helper.
     *
     * @param builder  the JPA {@link CriteriaBuilder} used to construct query predicates
     * @param query    the active {@link CriteriaQuery} (used for correlated subqueries such as format legalities)
     * @param root     the root {@link Card} entity in the query
     * @param ownerId  the trimmed unique Cognito/owner ID of the logged-in user
     * @param criteria the active {@link SearchCriteria} containing the user's selected filters
     * @return a mutable {@link List} of {@link Predicate} objects to be combined in the query's WHERE clause
     */
    private List<Predicate> buildPredicates(CriteriaBuilder builder, CriteriaQuery<?> query, Root<Card> root,
                                            String ownerId, SearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(builder.equal(root.get("ownerId"), ownerId));

        addNamePredicate(builder, root, predicates, criteria);
        addFilterTermPredicates(builder, root, predicates, "cardSetCode", criteria.getSetCodeTerms(), false);
        addFilterTermPredicates(builder, root, predicates, "cardRarity", criteria.getRarityTerms(), false);
        addOracleTextPredicate(builder, root, predicates, criteria.getOracleText());
        addFilterTermPredicates(builder, root, predicates, "cardType", criteria.getSuperTypeTerms(), true);
        addFilterTermPredicates(builder, root, predicates, "cardType", criteria.getCardTypeTerms(), true);
        addFilterTermPredicates(builder, root, predicates, "cardType", criteria.getSubTypeTerms(), true);
        addIncludeTogglePredicates(builder, root, predicates, criteria);
        addLegalityTermPredicates(builder, query, root, predicates, criteria.getLegalityTerms());

        return predicates;
    }

    /**
     * Appends a case-insensitive card name {@link Predicate} to the query filter list if a
     * search name is present in the criteria. Applies an exact match when {@code exactName}
     * is enabled, or a partial substring match ({@code LIKE %name%}) otherwise.
     *
     * @param builder    the JPA {@link CriteriaBuilder} used to construct the predicate
     * @param root       the root {@link Card} entity in the query
     * @param predicates the mutable list of top-level {@code WHERE} predicates to append to
     * @param criteria   the active {@link SearchCriteria} containing the target card name and exact-match flag
     */
    private void addNamePredicate(CriteriaBuilder builder, Root<Card> root,
                                  List<Predicate> predicates, SearchCriteria criteria) {
        if (!isPresent(criteria.getName())) {
            return;
        }
        String targetName = criteria.getName().trim().toLowerCase();
        if (criteria.isExactName()) {
            predicates.add(builder.equal(builder.lower(root.get(FIELD_CARD_NAME)), targetName));
        } else {
            predicates.add(builder.like(builder.lower(root.get(FIELD_CARD_NAME)), "%" + targetName + "%"));
        }
    }

    /**
     * Appends a case-insensitive Oracle rules text substring {@link Predicate}
     * ({@code LIKE %oracleText%}) to the query filter list when rules text is provided.
     *
     * @param builder    the JPA {@link CriteriaBuilder} used to construct the predicate
     * @param root       the root {@link Card} entity in the query
     * @param predicates the mutable list of top-level {@code WHERE} predicates to append to
     * @param oracleText the rules text search phrase entered by the user; ignored if null or blank
     */
    private void addOracleTextPredicate(CriteriaBuilder builder, Root<Card> root,
                                        List<Predicate> predicates, String oracleText) {
        if (isPresent(oracleText)) {
            predicates.add(builder.like(
                    builder.lower(root.get("cardOracleRulesText")),
                    "%" + oracleText.trim().toLowerCase() + "%"
            ));
        }
    }

    /**
     * Appends case-insensitive JPA Criteria {@link Predicate} filters for a list of
     * {@link SearchFilterTerm} items against a target {@link Card} entity field. Supports exact
     * or partial ({@code LIKE %value%}) matching, {@code IS}/{@code NOT} negation (preserving rows
     * where the column is {@code NULL} when negated), and sequential {@code AND}/{@code OR} grouping.
     *
     * @param builder      the JPA {@link CriteriaBuilder} used to construct predicates
     * @param root         the root {@link Card} entity in the query
     * @param predicates   the mutable list of top-level {@code WHERE} predicates to append to
     * @param fieldName    the {@link Card} entity attribute name to filter on (e.g., {@code "cardSetCode"}, {@code "cardType"})
     * @param filterTerms  the ordered list of {@link SearchFilterTerm} criteria to evaluate; ignored if null or empty
     * @param partialMatch {@code true} to match substrings with {@code LIKE %value%}, or {@code false} for exact equality
     */
    private void addFilterTermPredicates(CriteriaBuilder builder, Root<Card> root,
                                         List<Predicate> predicates, String fieldName,
                                         List<SearchFilterTerm> filterTerms, boolean partialMatch) {
        if (filterTerms == null || filterTerms.isEmpty()) {
            return;
        }

        List<List<Predicate>> andGroups = new ArrayList<>();
        List<Predicate> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : filterTerms) {
            if (term == null || !isPresent(term.getValue())) {
                continue;
            }

            String normalizedVal = term.getValue().trim().toLowerCase();
            Predicate matchPredicate = partialMatch
                    ? builder.like(builder.lower(root.get(fieldName)), "%" + normalizedVal + "%")
                    : builder.equal(builder.lower(root.get(fieldName)), normalizedVal);

            // Include NULL values when negated so rows with a null column aren't unexpectedly excluded
            Predicate finalPredicate = term.isNegated()
                    ? builder.or(builder.isNull(root.get(fieldName)), builder.not(matchPredicate))
                    : matchPredicate;

            if (!currentOrGroup.isEmpty() && !term.isJoinWithOr()) {
                andGroups.add(currentOrGroup);
                currentOrGroup = new ArrayList<>();
            }
            currentOrGroup.add(finalPredicate);
        }

        if (!currentOrGroup.isEmpty()) {
            andGroups.add(currentOrGroup);
        }

        for (List<Predicate> orGroup : andGroups) {
            if (orGroup.size() == 1) {
                predicates.add(orGroup.get(0));
            } else {
                predicates.add(builder.or(orGroup.toArray(new Predicate[0])));
            }
        }
    }

    /**
     * Appends JPA Criteria predicates for paired legality and format filter terms
     * (e.g., "legal:commander", "not_legal:standard"), supporting IS/NOT negation
     * and AND/OR grouping via correlated subqueries against the card_legalities collection.
     *
     * @param builder       the JPA CriteriaBuilder used to construct predicates
     * @param query         the parent CriteriaQuery used to create correlated subqueries
     * @param root          the root Card entity in the outer query
     * @param predicates    the mutable list of top-level WHERE predicates to append to
     * @param legalityTerms the parsed list of paired legality:format SearchFilterTerm objects
     */
    private void addLegalityTermPredicates(CriteriaBuilder builder, CriteriaQuery<?> query,
                                           Root<Card> root, List<Predicate> predicates,
                                           List<SearchFilterTerm> legalityTerms) {
        if (legalityTerms == null || legalityTerms.isEmpty()) {
            return;
        }

        List<List<Predicate>> andGroups = new ArrayList<>();
        List<Predicate> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : legalityTerms) {
            if (term == null || !isPresent(term.getValue())) {
                continue;
            }

            String[] parts = term.getValue().trim().toLowerCase().split(":", 2);
            if (parts.length != 2 || !isPresent(parts[0]) || !isPresent(parts[1])) {
                continue;
            }

            String targetStatus = parts[0].trim().replace(' ', '_');
            String targetFormat = parts[1].trim();

            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<Card> subRoot = subquery.from(Card.class);
            MapJoin<Card, String, String> legalitiesJoin = subRoot.joinMap("legalities");

            subquery.select(builder.literal(1))
                    .where(
                            builder.equal(subRoot.get("id"), root.get("id")),
                            builder.equal(builder.lower(legalitiesJoin.key()), targetFormat),
                            builder.equal(builder.lower(legalitiesJoin.value()), targetStatus)
                    );

            Predicate existsPredicate = builder.exists(subquery);
            Predicate finalPredicate = term.isNegated()
                    ? builder.not(existsPredicate)
                    : existsPredicate;

            if (!currentOrGroup.isEmpty() && !term.isJoinWithOr()) {
                andGroups.add(currentOrGroup);
                currentOrGroup = new ArrayList<>();
            }
            currentOrGroup.add(finalPredicate);
        }

        if (!currentOrGroup.isEmpty()) {
            andGroups.add(currentOrGroup);
        }

        for (List<Predicate> orGroup : andGroups) {
            if (orGroup.size() == 1) {
                predicates.add(orGroup.get(0));
            } else {
                predicates.add(builder.or(orGroup.toArray(new Predicate[0])));
            }
        }
    }

    /**
     * Appends JPA Criteria {@link Predicate} filters for the global inclusion toggles
     * (extras, variations, and multilingual printings). By default—when each flag is
     * {@code false}—excludes extra set types and layouts (tokens, emblems, memorabilia,
     * art series, minigames), card variations, and non-English printings while preserving
     * rows with {@code NULL} set type, layout, or language metadata.
     *
     * @param builder    the JPA {@link CriteriaBuilder} used to construct predicates
     * @param root       the root {@link Card} entity in the query
     * @param predicates the mutable list of top-level {@code WHERE} predicates to append to
     * @param criteria   the active {@link SearchCriteria} containing the inclusion toggle flags
     */
    private void addIncludeTogglePredicates(CriteriaBuilder builder, Root<Card> root,
                                            List<Predicate> predicates, SearchCriteria criteria) {
        if (!criteria.isIncludeExtras()) {
            predicates.add(builder.or(
                    builder.isNull(root.get("cardSetType")),
                    builder.not(builder.lower(root.get("cardSetType")).in(EXTRA_SET_TYPES))
            ));
            predicates.add(builder.or(
                    builder.isNull(root.get("cardLayout")),
                    builder.not(builder.lower(root.get("cardLayout")).in(EXTRA_LAYOUTS))
            ));
        }

        if (!criteria.isIncludeVariations()) {
            predicates.add(builder.isFalse(root.get("cardIsVariation")));
        }

        if (!criteria.isIncludeMultilingual()) {
            predicates.add(builder.or(
                    builder.isNull(root.get("cardLanguage")),
                    builder.equal(builder.lower(root.get("cardLanguage")), "en")
            ));
        }
    }

    /**
     * Deduplicates a list of {@link Card} entities according to the requested Scryfall-style
     * unique mode ({@code "cards"}, {@code "art"}, or {@code "prints"}), preserving the
     * encounter order of the first matching entry for each unique key.
     *
     * @param cards      the ordered list of {@link Card} records to deduplicate
     * @param uniqueMode the deduplication mode ({@code "prints"} returns all rows unchanged,
     *                   {@code "art"} deduplicates by artwork/illustration, and {@code "cards"}
     *                   or any null/blank value deduplicates by Oracle card identity)
     * @return a deduplicated {@link List} of {@link Card} instances in their original relative order
     */
    private List<Card> applyUniqueMode(List<Card> cards, String uniqueMode) {
        String mode = isPresent(uniqueMode) ? uniqueMode.trim().toLowerCase() : "cards";

        if ("prints".equals(mode)) {
            return cards;
        }

        Map<String, Card> uniqueCards = new LinkedHashMap<>();
        for (Card card : cards) {
            String key = resolveUniqueKey(card, mode);
            uniqueCards.putIfAbsent(key, card);
        }

        return new ArrayList<>(uniqueCards.values());
    }

    /**
     * Resolves the deduplication grouping key for a {@link Card} based on the active unique mode.
     * In {@code "art"} mode, prefers {@code illustrationId} with fallbacks to {@code scryfallUuid}
     * and the database {@code id}; in {@code "cards"} mode, prefers {@code scryfallOracleId} with
     * fallbacks to lowercase {@code cardName} and the database {@code id}.
     *
     * @param card the {@link Card} entity whose deduplication key is being resolved
     * @param mode the normalized lowercase deduplication mode ({@code "art"} or {@code "cards"})
     * @return a non-null {@link String} key uniquely identifying the card or artwork group
     */
    private String resolveUniqueKey(Card card, String mode) {
        if ("art".equals(mode)) {
            if (isPresent(card.getIllustrationId())) {
                return card.getIllustrationId();
            }
            return isPresent(card.getScryfallUuid()) ? card.getScryfallUuid() : String.valueOf(card.getId());
        }

        if (isPresent(card.getScryfallOracleId())) {
            return card.getScryfallOracleId();
        }
        return isPresent(card.getCardName()) ? card.getCardName().toLowerCase() : String.valueOf(card.getId());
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
}
