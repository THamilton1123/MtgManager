package com.magMan.persistence;

import com.magMan.entity.Card;
import com.magMan.scryfall.ScryfallSearchCriteria;
import com.magMan.scryfall.SearchFilterTerm;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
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

    private final Logger logger = LogManager.getLogger(this.getClass());

    /**
     * Searches a user's collection in MySQL using the same ScryfallSearchCriteria model
     * populated from index.jsp.
     *
     * @param ownerId  the unique Cognito/owner ID of the logged-in user
     * @param criteria the parsed search criteria from the HTTP request
     * @return matching cards in the user's collection, ordered by card name
     */
    public List<Card> searchCollection(String ownerId, ScryfallSearchCriteria criteria) {
        if (!isPresent(ownerId)) {
            return new ArrayList<>();
        }

        ScryfallSearchCriteria activeCriteria = (criteria != null) ? criteria : new ScryfallSearchCriteria();

        try (Session session = SessionFactoryProvider.getSessionFactory().openSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<Card> query = builder.createQuery(Card.class);
            Root<Card> root = query.from(Card.class);

            List<Predicate> predicates = buildPredicates(builder, root, ownerId.trim(), activeCriteria);

            query.select(root)
                    .where(builder.and(predicates.toArray(new Predicate[0])))
                    .orderBy(builder.asc(root.get(FIELD_CARD_NAME)));

            List<Card> results = session.createQuery(query).getResultList();
            logger.debug("Collection search returned {} raw rows for owner {}", results.size(), ownerId);

            return applyUniqueMode(results, activeCriteria.getUniqueMode());
        }
    }

    private List<Predicate> buildPredicates(CriteriaBuilder builder, Root<Card> root,
                                            String ownerId, ScryfallSearchCriteria criteria) {
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(builder.equal(root.get("ownerId"), ownerId));

        addNamePredicate(builder, root, predicates, criteria);
        addInListPredicate(builder, root, predicates, "cardSetCode", criteria.getSetCodes());
        addInListPredicate(builder, root, predicates, "cardRarity", criteria.getRarities());
        addOracleTextPredicate(builder, root, predicates, criteria.getOracleText());
        addTypeFilterPredicates(builder, root, predicates, criteria.getSuperTypeTerms());
        addTypeFilterPredicates(builder, root, predicates, criteria.getCardTypeTerms());
        addTypeFilterPredicates(builder, root, predicates, criteria.getSubTypeTerms());
        addIncludeTogglePredicates(builder, root, predicates, criteria);

        return predicates;
    }

    private void addNamePredicate(CriteriaBuilder builder, Root<Card> root,
                                  List<Predicate> predicates, ScryfallSearchCriteria criteria) {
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

    private void addInListPredicate(CriteriaBuilder builder, Root<Card> root,
                                    List<Predicate> predicates, String fieldName, List<String> rawValues) {
        if (rawValues == null || rawValues.isEmpty()) {
            return;
        }
        List<String> normalized = new ArrayList<>();
        for (String val : rawValues) {
            if (isPresent(val)) {
                normalized.add(val.trim().toLowerCase());
            }
        }
        if (!normalized.isEmpty()) {
            predicates.add(builder.lower(root.get(fieldName)).in(normalized));
        }
    }

    private void addOracleTextPredicate(CriteriaBuilder builder, Root<Card> root,
                                        List<Predicate> predicates, String oracleText) {
        if (isPresent(oracleText)) {
            predicates.add(builder.like(
                    builder.lower(root.get("cardOracleRulesText")),
                    "%" + oracleText.trim().toLowerCase() + "%"
            ));
        }
    }

    private void addTypeFilterPredicates(CriteriaBuilder builder, Root<Card> root,
                                         List<Predicate> predicates, List<SearchFilterTerm> filterTerms) {
        if (filterTerms == null || filterTerms.isEmpty()) {
            return;
        }

        List<List<Predicate>> andGroups = new ArrayList<>();
        List<Predicate> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : filterTerms) {
            if (term == null || !isPresent(term.getValue())) {
                continue;
            }

            String pattern = "%" + term.getValue().trim().toLowerCase() + "%";
            Predicate matchPredicate = builder.like(builder.lower(root.get("cardType")), pattern);
            Predicate finalPredicate = term.isNegated() ? builder.not(matchPredicate) : matchPredicate;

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

    private void addIncludeTogglePredicates(CriteriaBuilder builder, Root<Card> root,
                                            List<Predicate> predicates, ScryfallSearchCriteria criteria) {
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
     * Applies Scryfall-style unique deduplication ("cards", "art", or "prints").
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

    private boolean isPresent(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
