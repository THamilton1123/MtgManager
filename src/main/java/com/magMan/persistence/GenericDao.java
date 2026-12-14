package com.magMan.persistence;

import com.magMan.scryfall.SearchFilterTerm;
import jakarta.persistence.criteria.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Generic Data Access Object providing reusable Hibernate CRUD operations,
 * dynamic Criteria filtering, boolean {@link SearchFilterTerm} predicate builders,
 * and server-side paginated querying for any JPA entity type.
 *
 * @param <T> the entity type managed by this DAO
 */
public class GenericDao<T> {

    private final Class<T> type;
    private final Logger logger = LogManager.getLogger(this.getClass());

    /**
     * Functional callback allowing callers to supply entity-specific {@link Predicate}
     * filters (including joins and subqueries) without managing Hibernate sessions.
     *
     * @param <T> the root entity type
     */
    @FunctionalInterface
    public interface CriteriaSpecification<T> {
        List<Predicate> toPredicates(CriteriaBuilder builder, CriteriaQuery<?> query, Root<T> root);
    }

    /**
     * Functional callback allowing callers to supply a SQL grouping {@link Expression}
     * for deduplicated pagination queries.
     *
     * @param <T> the root entity type
     */
    @FunctionalInterface
    public interface GroupExpressionBuilder<T> {
        Expression<?> buildGroupExpression(CriteriaBuilder builder, Root<T> root);
    }

    /**
     * Instantiates a new Generic dao.
     *
     * @param type the entity type, for example, Card
     */
    public GenericDao(Class<T> type) {
        this.type = type;
    }

    /**
     * Gets an Entity by id.
     *
     * @param id the Entity id to search by
     * @return an Entity
     */
    public T getById(int id) {
        try (Session session = getSession()) {
            return session.get(type, id);
        }
    }

    /**
     * update Entity
     * @param entity  Entity to be updated
     */
    public void update(T entity) {
        try (Session session = getSession()) {
            Transaction transaction = session.beginTransaction();
            session.merge(entity);
            transaction.commit();
        }
    }

    /**
     * insert a new Entity
     * @param entity  Entity to be inserted
     */
    public int insert(T entity) {
        int id;
        try (Session session = getSession()) {
            Transaction transaction = session.beginTransaction();
            session.persist(entity);
            transaction.commit();
            id = getEntityId(entity);
            return id;
        }
    }

    /**
     * Delete an Entity
     * @param entity Entity to be deleted
     */
    public void delete(T entity) {
        try (Session session = getSession()) {
            Transaction transaction = session.beginTransaction();
            session.remove(entity);
            transaction.commit();
        }
    }


    /**
     * Gets all Entities
     *
     * @return all Entities
     */
    public List<T> getAll() {
        try (Session session = getSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);
            List<T> list = session.createQuery(query).getResultList();
            logger.debug("The list of {}: {} ", type, list);
            return list;
        }
    }

    /**
     * Get Entity by property (exact match)
     * sample usage: getByPropertyEqual("rulingDate", "2022-12-8")
     * sample usage: getByPropertyEqual("cardName", "Counterspell")
     */
    public List<T> getByPropertyEqual(String property, Object value) {
        try (Session session = getSession()) {
            logger.debug("Searching for {}s by {} == {}", type, property, value);
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);
            query.select(root).where(builder.equal(root.get(property), value));
            return session.createQuery(query).getResultList();
        }
    }

    /**
     * Get entity by property (like)
     * sample usage: getByPropertyLike("cardName", "in")
     * sample usage: getByPropertyLike("rulingText", "win the game")
     */
    public List<T> getByPropertyLike(String property, Object value) {
        try (Session session = getSession()) {
            logger.debug("Searching for {}s by {} like {}", type, property, value);
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);
            Expression<String> propertyPath = root.get(property);
            query.where(builder.like(propertyPath, "%" + value + "%"));
            return session.createQuery(query).getResultList();
        }
    }

    /**
     * Get Entities matching all exact property-value pairs in the map.
     *
     * @param propertyMap a map of entity field names to their exact target values
     * @return            a list of entities matching all specified exact criteria
     */
    public List<T> getByPropertiesEqual(Map<String, Object> propertyMap) {
        try (Session session = getSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);

            List<Predicate> predicates = new ArrayList<>();
            for (Map.Entry<String, Object> entry : propertyMap.entrySet()) {
                predicates.add(builder.equal(root.get(entry.getKey()), entry.getValue()));
            }

            query.select(root).where(builder.and(predicates.toArray(new Predicate[0])));
            return session.createQuery(query).getResultList();
        }
    }

    /**
     * Get Entities matching exact properties AND partial (LIKE) properties.
     *
     * @param equalMap a map of entity field names to their exact target values
     * @param likeMap  a map of entity field names to substrings for partial matching
     * @return         a list of entities matching all specified exact and partial criteria
     */
    public List<T> getByPropertiesEqualAndLike(Map<String, Object> equalMap, Map<String, String> likeMap) {
        try (Session session = getSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);

            List<Predicate> predicates = new ArrayList<>();
            if (equalMap != null) {
                for (Map.Entry<String, Object> entry : equalMap.entrySet()) {
                    predicates.add(builder.equal(root.get(entry.getKey()), entry.getValue()));
                }
            }
            if (likeMap != null) {
                for (Map.Entry<String, String> entry : likeMap.entrySet()) {
                    predicates.add(builder.like(root.get(entry.getKey()), "%" + entry.getValue() + "%"));
                }
            }

            query.select(root).where(builder.and(predicates.toArray(new Predicate[0])));
            return session.createQuery(query).getResultList();
        }
    }

    /**
     * Executes a dynamic Criteria query defined by the provided specification and
     * optional sort column.
     *
     * @param spec       callback that constructs the WHERE predicates (may be null)
     * @param sortField  optional entity property name to order by (may be null)
     * @param descending true to sort descending, false for ascending
     * @return all entities matching the specification
     */
    public List<T> findByCriteria(CriteriaSpecification<T> spec, String sortField, boolean descending) {
        try (Session session = getSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();
            CriteriaQuery<T> query = builder.createQuery(type);
            Root<T> root = query.from(type);

            if (spec != null) {
                List<Predicate> predicates = spec.toPredicates(builder, query, root);
                if (predicates != null && !predicates.isEmpty()) {
                    query.where(builder.and(predicates.toArray(new Predicate[0])));
                }
            }

            if (sortField != null && !sortField.trim().isEmpty()) {
                Order order = descending
                        ? builder.desc(root.get(sortField.trim()))
                        : builder.asc(root.get(sortField.trim()));
                query.orderBy(order);
            }

            return session.createQuery(query).getResultList();
        }
    }

    /**
     * Executes a server-side paginated query for any entity, supporting both standard
     * row-level pagination (when groupBuilder is null) and SQL-grouped deduplicated
     * pagination (when groupBuilder is provided).
     *
     * @param spec         callback that constructs the WHERE predicates for the entity
     * @param groupBuilder optional callback returning the expression to group by prior to slicing
     * @param offset       0-based starting row or group index (SQL OFFSET)
     * @param limit        maximum number of records or groups to return (SQL LIMIT); defaults to 25 if non-positive
     * @param sortField    entity property name to sort by (defaults to "id")
     * @param descending   true for descending order, false for ascending
     * @return a PaginatedResult containing the ordered page slice and total matching count
     */
    public PaginatedResult<T> findPaginated(CriteriaSpecification<T> spec,
                                            GroupExpressionBuilder<T> groupBuilder,
                                            int offset,
                                            int limit,
                                            String sortField,
                                            boolean descending) {
        int safeOffset = Math.max(0, offset);
        int safeLimit = (limit > 0) ? limit : 25;
        String safeSortField = (sortField != null && !sortField.trim().isEmpty()) ? sortField.trim() : "id";

        try (Session session = getSession()) {
            CriteriaBuilder builder = session.getCriteriaBuilder();

            long totalCount = countMatchingResults(session, builder, spec, groupBuilder);
            if (totalCount == 0 || safeOffset >= totalCount) {
                return new PaginatedResult<>(new ArrayList<>(), totalCount);
            }

            List<T> pageItems = (groupBuilder == null)
                    ? fetchUngroupedPage(session, builder, spec, safeOffset, safeLimit, safeSortField, descending)
                    : fetchGroupedPage(session, spec, groupBuilder, safeOffset, safeLimit, safeSortField, descending);

            return new PaginatedResult<>(pageItems, totalCount);
        }
    }

    /**
     * Counts the total number of records matching the given {@link CriteriaSpecification},
     * counting distinct groups when a {@link GroupExpressionBuilder} is provided or total
     * rows otherwise.
     *
     * @param session      the active Hibernate {@link Session}
     * @param builder      the JPA {@link CriteriaBuilder}
     * @param spec         callback that constructs the WHERE predicates (may be null)
     * @param groupBuilder optional callback returning the expression to count distinct groups by
     * @return the total number of matching rows or distinct groups
     */
    private long countMatchingResults(Session session,
                                      CriteriaBuilder builder,
                                      CriteriaSpecification<T> spec,
                                      GroupExpressionBuilder<T> groupBuilder) {
        CriteriaQuery<Long> countQuery = builder.createQuery(Long.class);
        Root<T> countRoot = countQuery.from(type);
        applySpecPredicates(builder, countQuery, countRoot, spec);

        if (groupBuilder != null) {
            countQuery.select(builder.countDistinct(groupBuilder.buildGroupExpression(builder, countRoot)));
        } else {
            countQuery.select(builder.count(countRoot));
        }

        return session.createQuery(countQuery).getSingleResult();
    }

    /**
     * Fetches a sorted, paginated slice of ungrouped entity rows matching the given
     * {@link CriteriaSpecification}, using entity {@code id} as a deterministic tie-breaker.
     *
     * @param session    the active Hibernate {@link Session}
     * @param builder    the JPA {@link CriteriaBuilder}
     * @param spec       callback that constructs the WHERE predicates (may be null)
     * @param offset     0-based starting row index (SQL OFFSET)
     * @param limit      maximum number of rows to return (SQL LIMIT)
     * @param sortField  validated entity property name to order by
     * @param descending {@code true} for descending order, {@code false} for ascending
     * @return an ordered {@link List} of entities for the requested page
     */
    private List<T> fetchUngroupedPage(Session session,
                                       CriteriaBuilder builder,
                                       CriteriaSpecification<T> spec,
                                       int offset,
                                       int limit,
                                       String sortField,
                                       boolean descending) {
        CriteriaQuery<T> dataQuery = builder.createQuery(type);
        Root<T> dataRoot = dataQuery.from(type);
        applySpecPredicates(builder, dataQuery, dataRoot, spec);

        Order primaryOrder = descending
                ? builder.desc(dataRoot.get(sortField))
                : builder.asc(dataRoot.get(sortField));

        dataQuery.select(dataRoot)
                .orderBy(primaryOrder, builder.asc(dataRoot.get("id")));

        return session.createQuery(dataQuery)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();
    }

    /**
     * Fetches a sorted, paginated slice of deduplicated entities by selecting one
     * representative {@code MIN(id)} per group and hydrating those entities in order.
     *
     * @param session      the active Hibernate {@link Session}
     * @param spec         callback that constructs the WHERE predicates (may be null)
     * @param groupBuilder callback returning the SQL expression to group by
     * @param offset       0-based starting group index (SQL OFFSET)
     * @param limit        maximum number of groups to return (SQL LIMIT)
     * @param sortField    validated entity property name to order groups by
     * @param descending   {@code true} for descending order, {@code false} for ascending
     * @return an ordered {@link List} of representative entities for the requested page
     */
    private List<T> fetchGroupedPage(Session session,
                                     CriteriaSpecification<T> spec,
                                     GroupExpressionBuilder<T> groupBuilder,
                                     int offset,
                                     int limit,
                                     String sortField,
                                     boolean descending) {
        CriteriaBuilder builder = session.getCriteriaBuilder();
        CriteriaQuery<Integer> idQuery = builder.createQuery(Integer.class);
        Root<T> idRoot = idQuery.from(type);
        applySpecPredicates(builder, idQuery, idRoot, spec);

        Expression<?> groupExpr = groupBuilder.buildGroupExpression(builder, idRoot);
        Expression<?> sortAggregate = descending
                ? builder.max(idRoot.get(sortField))
                : builder.min(idRoot.get(sortField));
        Order groupOrder = descending
                ? builder.desc(sortAggregate)
                : builder.asc(sortAggregate);

        idQuery.select(builder.min(idRoot.get("id")))
                .groupBy(groupExpr)
                .orderBy(groupOrder, builder.asc(builder.min(idRoot.get("id"))));

        List<Integer> pageIds = session.createQuery(idQuery)
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();

        return pageIds.isEmpty() ? new ArrayList<>() : hydrateEntitiesInOrder(session, pageIds);
    }

    /**
     * Loads the entities corresponding to {@code pageIds} in a single {@code IN} query and
     * reorders them to match the exact sequence of IDs in {@code pageIds}.
     *
     * @param session the active Hibernate {@link Session}
     * @param pageIds the ordered list of entity primary key IDs to hydrate
     * @return a {@link List} of hydrated entities preserving the order of {@code pageIds}
     */
    private List<T> hydrateEntitiesInOrder(Session session, List<Integer> pageIds) {
        CriteriaBuilder builder = session.getCriteriaBuilder();
        CriteriaQuery<T> entityQuery = builder.createQuery(type);
        Root<T> entityRoot = entityQuery.from(type);
        entityQuery.select(entityRoot).where(entityRoot.get("id").in(pageIds));

        Map<Integer, T> entitiesById = new LinkedHashMap<>();
        for (T entity : session.createQuery(entityQuery).getResultList()) {
            entitiesById.put(getEntityId(entity), entity);
        }

        List<T> orderedResults = new ArrayList<>();
        for (Integer id : pageIds) {
            T match = entitiesById.get(id);
            if (match != null) {
                orderedResults.add(match);
            }
        }
        return orderedResults;
    }

    /**
     * Builds case-insensitive JPA Criteria predicates for a list of {@link SearchFilterTerm}
     * items against any entity {@link String} property, supporting exact/partial matching,
     * null-safe negation, and sequential {@code AND}/{@code OR} grouping.
     *
     * @param builder      the JPA {@link CriteriaBuilder}
     * @param root         the query {@link Root}
     * @param fieldName    the entity property name to filter on
     * @param filterTerms  the ordered list of {@link SearchFilterTerm} rules
     * @param partialMatch true for {@code LIKE %value%}, false for exact equality
     * @return a list of grouped top-level {@link Predicate} objects ready for {@code WHERE}
     */
    public List<Predicate> buildFilterTermPredicates(CriteriaBuilder builder,
                                                     Root<T> root,
                                                     String fieldName,
                                                     List<SearchFilterTerm> filterTerms,
                                                     boolean partialMatch) {
        return combineAndOrTerms(builder, filterTerms, term -> {
            if (term == null || term.getValue() == null || term.getValue().trim().isEmpty()) {
                return null;
            }
            String normalizedVal = term.getValue().trim().toLowerCase();
            Predicate matchPredicate = partialMatch
                    ? builder.like(builder.lower(root.get(fieldName)), "%" + normalizedVal + "%")
                    : builder.equal(builder.lower(root.get(fieldName)), normalizedVal);

            return term.isNegated()
                    ? builder.or(builder.isNull(root.get(fieldName)), builder.not(matchPredicate))
                    : matchPredicate;
        });
    }

    /**
     * Combines an ordered list of {@link SearchFilterTerm} items into {@code AND}-joined
     * groups of {@code OR}-joined {@link Predicate} objects using a caller-supplied term mapper.
     *
     * @param builder         the JPA {@link CriteriaBuilder}
     * @param terms           the ordered list of {@link SearchFilterTerm} rules
     * @param predicateMapper function converting each valid term into a {@link Predicate}
     * @return a list of top-level {@link Predicate} objects to be combined with {@code AND}
     */
    public List<Predicate> combineAndOrTerms(CriteriaBuilder builder,
                                             List<SearchFilterTerm> terms,
                                             Function<SearchFilterTerm, Predicate> predicateMapper) {
        List<Predicate> result = new ArrayList<>();
        if (terms == null || terms.isEmpty()) {
            return result;
        }

        List<List<Predicate>> andGroups = new ArrayList<>();
        List<Predicate> currentOrGroup = new ArrayList<>();

        for (SearchFilterTerm term : terms) {
            Predicate predicate = predicateMapper.apply(term);
            if (predicate == null) {
                continue;
            }

            if (!currentOrGroup.isEmpty() && !term.isJoinWithOr()) {
                andGroups.add(currentOrGroup);
                currentOrGroup = new ArrayList<>();
            }
            currentOrGroup.add(predicate);
        }

        if (!currentOrGroup.isEmpty()) {
            andGroups.add(currentOrGroup);
        }

        for (List<Predicate> orGroup : andGroups) {
            result.add(orGroup.size() == 1
                    ? orGroup.get(0)
                    : builder.or(orGroup.toArray(new Predicate[0])));
        }
        return result;
    }

    /**
     * Applies any predicates produced by the given {@link CriteriaSpecification} to the query's WHERE clause.
     *
     * @param builder the JPA {@link CriteriaBuilder}
     * @param query   the active {@link CriteriaQuery}
     * @param root    the root entity {@link Root}
     * @param spec    the optional {@link CriteriaSpecification} callback
     */
    private void applySpecPredicates(CriteriaBuilder builder,
                                     CriteriaQuery<?> query,
                                     Root<T> root,
                                     CriteriaSpecification<T> spec) {
        if (spec != null) {
            List<Predicate> predicates = spec.toPredicates(builder, query, root);
            if (predicates != null && !predicates.isEmpty()) {
                query.where(builder.and(predicates.toArray(new Predicate[0])));
            }
        }
    }

    /**
     * Returns an open session from the SessionFactory.
     *
     * @return an open Hibernate {@link Session}
     */
    private Session getSession() {
        return SessionFactoryProvider.getSessionFactory().openSession();
    }

    /**
     * Gets the integer primary key ID of the given entity via reflection.
     *
     * @param entity the entity instance
     * @return the entity's integer ID
     */
    public int getEntityId(T entity) {
        try {
            Method method = entity.getClass().getMethod("getId");
            return (Integer) method.invoke(entity);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException("Error: " + entity.getClass().getSimpleName() + " is missing a getId() method!", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch ID via reflection", e);
        }
    }
}
