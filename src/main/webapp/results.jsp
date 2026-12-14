<%@include file="taglib.jsp" %>
<c:set var="title" value="Search Results" />

<html>
<c:import url="/head.jsp" />
<body>

<c:import url="/navbar.jsp">
    <c:param name="containerClass" value="container-fluid" />
    <c:param name="collapseId" value="results-nav" />
    <c:param name="showHome" value="true" />
</c:import>

<div class="container-fluid">
    <c:set var="displayTotalCount" value="${not empty totalCardsCount ? totalCardsCount : cards.size()}" />
    <h2 style="margin-top: 0; margin-bottom: 20px;">${searchLocation} Search Results (${displayTotalCount})</h2>

    <c:if test="${isCollectionPaginated}">
        <c:import url="/paginationBar.jsp">
            <c:param name="position" value="top" />
        </c:import>
    </c:if>

    <div class="table-responsive">
        <table id="cardTable" data-server-paginated="${isCollectionPaginated == true ? 'true' : 'false'}"
               class="display table table-hover" cellspacing="0" width="100%">
            <thead>
            <tr>
                <c:if test="${searchLocation == 'Your Collection'}">
                    <th>
                        <c:choose>
                            <c:when test="${isCollectionPaginated}">
                                <a href="searchCard?${baseFilterQuery}&page=1&pageSize=${pageSize}&sortField=id&sortDir=${sortField == 'id' && sortDir == 'asc' ? 'desc' : 'asc'}" style="color: inherit;">
                                    DB ID ${sortField == 'id' ? (sortDir == 'asc' ? '&uarr;' : '&darr;') : ''}
                                </a>
                            </c:when>
                            <c:otherwise>DB ID</c:otherwise>
                        </c:choose>
                    </th>
                </c:if>
                <th>Card Image</th>
                <th>
                    <c:choose>
                        <c:when test="${isCollectionPaginated}">
                            <a href="searchCard?${baseFilterQuery}&page=1&pageSize=${pageSize}&sortField=scryfallUuid&sortDir=${sortField == 'scryfallUuid' && sortDir == 'asc' ? 'desc' : 'asc'}" style="color: inherit;">
                                ScryFall UUID ${sortField == 'scryfallUuid' ? (sortDir == 'asc' ? '&uarr;' : '&darr;') : ''}
                            </a>
                        </c:when>
                        <c:otherwise>ScryFall UUID</c:otherwise>
                    </c:choose>
                </th>
                <th>
                    <c:choose>
                        <c:when test="${isCollectionPaginated}">
                            <a href="searchCard?${baseFilterQuery}&page=1&pageSize=${pageSize}&sortField=cardName&sortDir=${sortField == 'cardName' && sortDir == 'asc' ? 'desc' : 'asc'}" style="color: inherit;">
                                Card Name ${sortField == 'cardName' ? (sortDir == 'asc' ? '&uarr;' : '&darr;') : ''}
                            </a>
                        </c:when>
                        <c:otherwise>Card Name</c:otherwise>
                    </c:choose>
                </th>
                <th>
                    <c:choose>
                        <c:when test="${isCollectionPaginated}">
                            <a href="searchCard?${baseFilterQuery}&page=1&pageSize=${pageSize}&sortField=cardCmc&sortDir=${sortField == 'cardCmc' && sortDir == 'asc' ? 'desc' : 'asc'}" style="color: inherit;">
                                Card CMC ${sortField == 'cardCmc' ? (sortDir == 'asc' ? '&uarr;' : '&darr;') : ''}
                            </a>
                        </c:when>
                        <c:otherwise>Card CMC</c:otherwise>
                    </c:choose>
                </th>
                <th>
                    <c:choose>
                        <c:when test="${isCollectionPaginated}">
                            <a href="searchCard?${baseFilterQuery}&page=1&pageSize=${pageSize}&sortField=cardType&sortDir=${sortField == 'cardType' && sortDir == 'asc' ? 'desc' : 'asc'}" style="color: inherit;">
                                Card Type ${sortField == 'cardType' ? (sortDir == 'asc' ? '&uarr;' : '&darr;') : ''}
                            </a>
                        </c:when>
                        <c:otherwise>Card Type</c:otherwise>
                    </c:choose>
                </th>
                <c:if test="${searchLocation == 'Your Collection'}">
                    <th>
                        <c:choose>
                            <c:when test="${isCollectionPaginated}">
                                <a href="searchCard?${baseFilterQuery}&page=1&pageSize=${pageSize}&sortField=cardQuantity&sortDir=${sortField == 'cardQuantity' && sortDir == 'asc' ? 'desc' : 'asc'}" style="color: inherit;">
                                    Card Quantity ${sortField == 'cardQuantity' ? (sortDir == 'asc' ? '&uarr;' : '&darr;') : ''}
                                </a>
                            </c:when>
                            <c:otherwise>Card Quantity</c:otherwise>
                        </c:choose>
                    </th>
                </c:if>
                <th>Card Rulings</th>
            </tr>
            </thead>
            <tbody>
            <c:if test="${not isCollectionServerSide}">
                <c:forEach items="${cards}" var="card">
                    <tr>
                        <c:if test="${searchLocation == 'Your Collection'}">
                            <td>${card.id}</td>
                        </c:if>
                        <td>
                            <div class="card-cell-layout">
                                <img src="${card.imageUrl}" alt="${card.cardName}" class="card-art-img">

                                <div class="card-actions-col">
                                    <form action="UpdateCollection" method="post" class="card-action-box">
                                        <input type="hidden" name="cardName" value="${card.cardName}">
                                        <input type="hidden" name="cardCmc" value="${card.cardCmc}">
                                        <input type="hidden" name="cardType" value="${card.cardType}">
                                        <input type="hidden" name="imageUrl" value="${card.imageUrl}">
                                        <input type="hidden" name="scryfallUuid" value="${card.scryfallUuid}">
                                        <input type="hidden" name="cardRarity" value="${card.cardRarity}">
                                        <input type="hidden" name="cardSetCode" value="${card.cardSetCode}">
                                        <input type="hidden" name="cardSetType" value="${card.cardSetType}">
                                        <input type="hidden" name="cardLayout" value="${card.cardLayout}">
                                        <input type="hidden" name="cardIsVariation" value="${card.cardIsVariation}">
                                        <input type="hidden" name="cardOracleRulesText" value="<c:out value='${card.cardOracleRulesText}'/>">
                                        <input type="hidden" name="cardLanguage" value="${card.cardLanguage}">
                                        <input type="hidden" name="illustrationId" value="${card.illustrationId}">
                                        <input type="hidden" name="scryfallOracleId" value="${card.scryfallOracleId}">
                                        <c:set var="legalitiesParam" value="" />
                                        <c:forEach items="${card.legalities}" var="entry" varStatus="loop">
                                            <c:set var="legalitiesParam" value="${legalitiesParam}${loop.first ? '' : ','}${entry.key}:${entry.value}" />
                                        </c:forEach>
                                        <input type="hidden" name="cardLegalities" value="<c:out value='${legalitiesParam}'/>">

                                        <label for="add-qty-${card.scryfallUuid}" style="margin: 0; font-size: 0.9em;">Add Qty:</label>
                                        <input type="number" id="add-qty-${card.scryfallUuid}" name="quantity" value="1" min="1"
                                               class="form-control input-sm" style="width: 75px;" required>

                                        <button type="submit" name="action" value="add" class="btn btn-success btn-sm">Add</button>
                                    </form>

                                    <c:if test="${searchLocation == 'Your Collection'}">
                                        <form action="UpdateCollection" method="post" class="card-action-box remove-box">
                                            <input type="hidden" name="cardId" value="${card.id}">
                                            <input type="hidden" name="cardName" value="${card.cardName}">
                                            <input type="hidden" name="scryfallUuid" value="${card.scryfallUuid}">

                                            <label for="remove-qty-${card.id}" style="margin: 0; font-size: 0.9em;">Remove Qty:</label>
                                            <input type="number" id="remove-qty-${card.id}" name="quantity" value="1" min="1" max="${card.cardQuantity}"
                                                   class="form-control input-sm" style="width: 75px;" required>

                                            <button type="submit" name="action" value="remove" class="btn btn-danger btn-sm">Remove</button>
                                        </form>
                                    </c:if>
                                </div>
                            </div>
                        </td>
                        <td>${card.scryfallUuid}</td>
                        <td><strong>${card.cardName}</strong></td>
                        <td>${card.cardCmc}</td>
                        <td>${card.cardType}</td>
                        <c:if test="${searchLocation == 'Your Collection'}">
                            <td>${card.cardQuantity}</td>
                        </c:if>
                        <td>
                            <ul style="padding-left: 18px; margin-bottom: 0;">
                                <c:forEach items="${card.rulings}" var="ruling">
                                    <li style="margin-bottom: 6px;"><strong>${ruling.rulingDate}:</strong><br/>${ruling.rulingText}</li>
                                </c:forEach>
                            </ul>
                        </td>
                    </tr>
                </c:forEach>
            </c:if>
            </tbody>
        </table>
    </div>

    <c:if test="${isCollectionPaginated}">
        <c:import url="/paginationBar.jsp">
            <c:param name="position" value="bottom" />
        </c:import>
    </c:if>
</div>

<script src="${pageContext.request.contextPath}/js/results.js"></script>

</body>
</html>
