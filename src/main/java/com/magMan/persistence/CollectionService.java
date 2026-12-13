package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.scryfall.SearchCriteria;
import com.magMan.scryfall.SearchFilterTerm;
import jakarta.persistence.criteria.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Domain-specific Data Access Object for querying a user's MTG {@link Card} collection.
 * Translates {@link SearchCriteria} into Card-specific JPA predicates and deduplication
 * keys, delegating query execution and pagination to {@link GenericDao}.
 */
public class CollectionService {

    private static final String FIELD_CARD_NAME = "cardName";
    private static final Set<String> EXTRA_SET_TYPES = Set.of("token", "memorabilia", "minigame");
    private static final Set<String> EXTRA_LAYOUTS = Set.of("token", "double_faced_token", "emblem", "art_series");
    private static final Set<String> SORTABLE_COLUMNS = Set.of(
            "id", "scryfallUuid", "cardName", "cardCmc", "cardType", "cardQuantity"
    );

    private final GenericDao<Card> cardDao;

    /**
     * Instantiates a new CollectionService backed by {@link GenericDao} for {@link Card} entities.
     */
    public CollectionService() {
        this.cardDao = new GenericDao<>(Card.class);
    }

    /**
     * Searches a user's collection in MySQL using the {@link SearchCriteria} model,
     * sorted alphabetically by card name and deduplicated by the requested unique mode.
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
        String trimmedOwner = ownerId.trim();

        List<Card> results = cardDao.findByCriteria(
                (builder, query, root) -> buildPredicates(builder, query, root, trimmedOwner, activeCriteria),
                FIELD_CARD_NAME,
                false
        );

        return applyUniqueMode(results, activeCriteria.getUniqueMode());
    }

    /**
     * Searches a user's collection with server-side pagination, sorting, and unique deduplication
     * via {@link GenericDao#findPaginated}.
     *
     * @param ownerId   the unique Cognito/owner ID of the logged-in user
     * @param criteria  the parsed search criteria from the HTTP request
     * @param offset    0-based starting row index (SQL OFFSET)
     * @param limit     maximum number of records to return (SQL LIMIT)
     * @param sortField entity property name to sort by (defaults to "cardName")
     * @param sortDir   sort direction ("asc" or "desc", defaults to "asc")
     * @return a {@link PaginatedResult} containing the requested page of cards and total match count
     */
    public PaginatedResult<Card> searchCollectionPaginated(String ownerId,
                                                           SearchCriteria criteria,
                                                           int offset,
                                                           int limit,
                                                           String sortField,
                                                           String sortDir) {
        if (!isPresent(ownerId)) {
            return new PaginatedResult<>(new ArrayList<>(), 0L);
        }

        SearchCriteria activeCriteria = (criteria != null) ? criteria : new SearchCriteria();
        String trimmedOwner = ownerId.trim();
        String safeSortField = (isPresent(sortField) && SORTABLE_COLUMNS.contains(sortField.trim()))
                ? sortField.trim()
                : FIELD_CARD_NAME;
        boolean descending = "desc".equalsIgnoreCase(sortDir);
        String mode = isPresent(activeCriteria.getUniqueMode())
                ? activeCriteria.getUniqueMode().trim().toLowerCase()
                : "cards";

        GenericDao.GroupExpressionBuilder<Card> groupBuilder = "prints".equals(mode)
                ? null
                : (builder, root) -> buildUniqueGroupExpression(builder, root, mode);

        return cardDao.findPaginated(
                (builder, query, root) -> buildPredicates(builder, query, root, trimmedOwner, activeCriteria),
                groupBuilder,
                offset,
                limit,
                safeSortField,
                descending
        );
    }

    /**
     * Builds the SQL grouping {@link Expression} used for deduplicating printings in
     * {@code "cards"} or {@code "art"} unique mode.
     *
     * @param builder the JPA {@link CriteriaBuilder}
     * @param root    the root {@link Card} entity
     * @param mode    the normalized deduplication mode ("art" or "cards")
     * @return an {@link Expression} resolving the deduplication group key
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
     * Builds the complete list of Card-specific JPA Criteria {@link Predicate} filters
     * for querying a user's collection, delegating generic filter-term grouping to {@link GenericDao}.
     *
     * @param builder  the JPA {@link CriteriaBuilder}
     * @param query    the active {@link CriteriaQuery}
     * @param root     the root {@link Card} entity
     * @param ownerId  the trimmed owner ID of the logged-in user
     * @param criteria the active {@link SearchCriteria} filters
     * @return a mutable list of {@link Predicate} objects for the query's WHERE clause
     */
    private List<Predicate> buildPredicates(CriteriaBuilder builder, CriteriaQuery<?> query, Root<Card> root,
                                            String ownerId, SearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(builder.equal(root.get("user").get("cognitoSub"), ownerId));

        addNamePredicate(builder, root, predicates, criteria);
        predicates.addAll(cardDao.buildFilterTermPredicates(builder, root, "cardSetCode", criteria.getSetCodeTerms(), false));
        predicates.addAll(cardDao.buildFilterTermPredicates(builder, root, "cardRarity", criteria.getRarityTerms(), false));
        addOracleTextPredicate(builder, root, predicates, criteria.getOracleText());
        predicates.addAll(cardDao.buildFilterTermPredicates(builder, root, "cardType", criteria.getSuperTypeTerms(), true));
        predicates.addAll(cardDao.buildFilterTermPredicates(builder, root, "cardType", criteria.getCardTypeTerms(), true));
        predicates.addAll(cardDao.buildFilterTermPredicates(builder, root, "cardType", criteria.getSubTypeTerms(), true));
        addIncludeTogglePredicates(builder, root, predicates, criteria);
        addLegalityTermPredicates(builder, query, root, predicates, criteria.getLegalityTerms());

        return predicates;
    }

    /**
     * Appends a case-insensitive card name {@link Predicate} to the query filter list if a
     * search name is present in the criteria.
     *
     * @param builder    the JPA {@link CriteriaBuilder}
     * @param root       the root {@link Card} entity
     * @param predicates the mutable list of top-level WHERE predicates
     * @param criteria   the active {@link SearchCriteria}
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
     * when rules text is provided.
     *
     * @param builder    the JPA {@link CriteriaBuilder}
     * @param root       the root {@link Card} entity
     * @param predicates the mutable list of top-level WHERE predicates
     * @param oracleText the rules text search phrase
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
     * Appends format legality {@link Predicate} filters using a correlated subquery against
     * the Card's {@code legalities} map, delegating {@code AND}/{@code OR} grouping to {@link GenericDao}.
     *
     * @param builder      the JPA {@link CriteriaBuilder}
     * @param query        the active {@link CriteriaQuery}
     * @param root         the root {@link Card} entity
     * @param predicates   the mutable list of top-level WHERE predicates
     * @param legalityTerms the ordered list of legality filter terms
     */
    private void addLegalityTermPredicates(CriteriaBuilder builder, CriteriaQuery<?> query,
                                           Root<Card> root, List<Predicate> predicates,
                                           List<SearchFilterTerm> legalityTerms) {
        List<Predicate> legalityPredicates = cardDao.combineAndOrTerms(builder, legalityTerms, term -> {
            if (term == null || !isPresent(term.getValue())) {
                return null;
            }

            String[] parts = term.getValue().trim().toLowerCase().split(":", 2);
            if (parts.length != 2 || !isPresent(parts[0]) || !isPresent(parts[1])) {
                return null;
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
            return term.isNegated()
                    ? builder.not(existsPredicate)
                    : existsPredicate;
        });

        predicates.addAll(legalityPredicates);
    }

    /**
     * Appends JPA Criteria {@link Predicate} filters for the global inclusion toggles
     * (extras, variations, and multilingual printings).
     *
     * @param builder    the JPA {@link CriteriaBuilder}
     * @param root       the root {@link Card} entity
     * @param predicates the mutable list of top-level WHERE predicates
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
     * unique mode ("cards", "art", or "prints"), preserving first-seen order.
     *
     * @param cards      the ordered list of {@link Card} records to deduplicate
     * @param uniqueMode the deduplication mode
     * @return a deduplicated list of {@link Card} instances in their original relative order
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
     *
     * @param card the {@link Card} entity
     * @param mode the normalized lowercase deduplication mode ("art" or "cards")
     * @return a non-null grouping key string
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
     * @param value the string to inspect
     * @return true if non-null and not blank, false otherwise
     */
    private boolean isPresent(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
