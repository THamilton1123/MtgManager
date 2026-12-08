<%@include file="taglib.jsp" %>
<c:set var="title" value="Search Results" />

<html>
<c:import url="/head.jsp" />
<body>

<!-- Responsive Navigation Bar -->
<nav class="navbar navbar-inverse">
    <div class="container-fluid">
        <div class="navbar-header">
            <button type="button" class="navbar-toggle collapsed" data-toggle="collapse" data-target="#results-nav" aria-expanded="false">
                <span class="sr-only">Toggle navigation</span>
                <span class="icon-bar"></span>
                <span class="icon-bar"></span>
                <span class="icon-bar"></span>
            </button>
            <a class="navbar-brand" href="${pageContext.request.contextPath}/">MTG Manager</a>
        </div>

        <div class="collapse navbar-collapse" id="results-nav">
            <ul class="nav navbar-nav navbar-right">
                <li><a href="${pageContext.request.contextPath}/">Home</a></li>
                <li><a href="${pageContext.request.contextPath}/logOut">Log Out</a></li>
            </ul>
        </div>
    </div>
</nav>

<div class="container-fluid">
    <c:set var="displayTotalCount" value="${not empty totalCardsCount ? totalCardsCount : cards.size()}" />
    <h2 style="margin-top: 0; margin-bottom: 20px;">${searchLocation} Search Results (${displayTotalCount})</h2>

    <c:if test="${isCollectionPaginated}">
        <c:set var="pagingBaseUrl" value="searchCard?${baseFilterQuery}&sortField=${sortField}&sortDir=${sortDir}" />
        <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; margin-bottom: 12px;">
            <form action="searchCard" method="get" class="form-inline" style="margin: 0;">
                <c:forEach items="${paramValues}" var="entry">
                    <c:if test="${entry.key != 'page' && entry.key != 'pageSize'}">
                        <c:forEach items="${entry.value}" var="val">
                            <input type="hidden" name="<c:out value='${entry.key}'/>" value="<c:out value='${val}'/>">
                        </c:forEach>
                    </c:if>
                </c:forEach>
                <input type="hidden" name="page" value="1">
                <label for="topPageSize" style="margin-right: 6px;">Show</label>
                <select id="topPageSize" name="pageSize" class="form-control input-sm"
                        onchange="sessionStorage.setItem('resultsScrollY', window.scrollY);
                        window.location.href='${pagingBaseUrl}&page=1&pageSize=' + this.value">
                    <option value="10" ${pageSize == 10 ? 'selected' : ''}>10</option>
                    <option value="25" ${pageSize == 25 ? 'selected' : ''}>25</option>
                    <option value="50" ${pageSize == 50 ? 'selected' : ''}>50</option>
                    <option value="100" ${pageSize == 100 ? 'selected' : ''}>100</option>
                </select>
                <span style="margin-left: 6px;">entries (Page ${currentPage} of ${totalPages})</span>
            </form>

            <div class="btn-group btn-group-sm">
                <a href="${pagingBaseUrl}&pageSize=${pageSize}&page=${currentPage - 1}"
                   class="btn btn-default ${currentPage <= 1 ? 'disabled' : ''}">Previous</a>

                <c:set var="startPage" value="${currentPage - 2 > 1 ? currentPage - 2 : 1}" />
                <c:set var="endPage" value="${startPage + 4 < totalPages ? startPage + 4 : totalPages}" />
                <c:forEach begin="${startPage}" end="${endPage}" var="p">
                    <a href="${pagingBaseUrl}&pageSize=${pageSize}&page=${p}"
                       class="btn ${p == currentPage ? 'btn-primary' : 'btn-default'}">${p}</a>
                </c:forEach>

                <a href="${pagingBaseUrl}&pageSize=${pageSize}&page=${currentPage + 1}"
                   class="btn btn-default ${currentPage >= totalPages ? 'disabled' : ''}">Next</a>
            </div>
        </div>
    </c:if>

    <div class="table-responsive">
        <table id="cardTable" class="display table table-hover" cellspacing="0" width="100%">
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
                                    <form action="UpdateCollection" method="post" class="card-action-box"
                                          onsubmit="return confirm('Add ' + this.quantity.value + ' copy/copies of ' + this.cardName.value + ' to your collection?');">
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
                                        <form action="UpdateCollection" method="post" class="card-action-box remove-box"
                                              onsubmit="return confirm('Are you sure you want to remove ' + this.quantity.value + ' copy/copies of ' + this.cardName.value + '?');">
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
        <c:set var="pagingBaseUrl" value="searchCard?${baseFilterQuery}&sortField=${sortField}&sortDir=${sortDir}" />
        <div class="mtg-sticky-bottom-bar mtg-pagination-bar">
            <form action="searchCard" method="get" class="form-inline" style="margin: 0;">
                <c:forEach items="${paramValues}" var="entry">
                    <c:if test="${entry.key != 'page' && entry.key != 'pageSize'}">
                        <c:forEach items="${entry.value}" var="val">
                            <input type="hidden" name="<c:out value='${entry.key}'/>" value="<c:out value='${val}'/>">
                        </c:forEach>
                    </c:if>
                </c:forEach>
                <input type="hidden" name="page" value="1">
                <label for="bottomPageSize" style="margin-right: 6px;">Show</label>
                <select id="bottomPageSize" name="pageSize" class="form-control input-sm"
                        onchange="sessionStorage.setItem('resultsScrollY', window.scrollY);
                        window.location.href='${pagingBaseUrl}&page=1&pageSize=' + this.value">
                    <option value="10" ${pageSize == 10 ? 'selected' : ''}>10</option>
                    <option value="25" ${pageSize == 25 ? 'selected' : ''}>25</option>
                    <option value="50" ${pageSize == 50 ? 'selected' : ''}>50</option>
                    <option value="100" ${pageSize == 100 ? 'selected' : ''}>100</option>
                </select>
                <span style="margin-left: 6px;">entries (Page ${currentPage} of ${totalPages})</span>
            </form>

            <button type="button" class="btn btn-primary btn-sm"
                    onclick="window.scrollTo({ top: 0, behavior: 'smooth' });">
                &uarr; Back to Top
            </button>

            <div class="btn-group btn-group-sm">
                <a href="${pagingBaseUrl}&pageSize=${pageSize}&page=${currentPage - 1}"
                   class="btn btn-default ${currentPage <= 1 ? 'disabled' : ''}">Previous</a>

                <c:set var="startPage" value="${currentPage - 2 > 1 ? currentPage - 2 : 1}" />
                <c:set var="endPage" value="${startPage + 4 < totalPages ? startPage + 4 : totalPages}" />
                <c:forEach begin="${startPage}" end="${endPage}" var="p">
                    <a href="${pagingBaseUrl}&pageSize=${pageSize}&page=${p}"
                       class="btn ${p == currentPage ? 'btn-primary' : 'btn-default'}">${p}</a>
                </c:forEach>

                <a href="${pagingBaseUrl}&pageSize=${pageSize}&page=${currentPage + 1}"
                   class="btn btn-default ${currentPage >= totalPages ? 'disabled' : ''}">Next</a>
            </div>
        </div>
    </c:if>
</div>

<script type="text/javascript" class="init">
    $(document).ready(function () {
        const savedScrollY = sessionStorage.getItem('resultsScrollY');
        if (savedScrollY !== null) {
            window.scrollTo(0, parseInt(savedScrollY, 10));
            sessionStorage.removeItem('resultsScrollY');
        }

        const isServerPaginated = ${isCollectionPaginated == true ? 'true' : 'false'};

        if (isServerPaginated) {
            $('#cardTable').DataTable({
                "paging": false,
                "ordering": false,
                "info": false,
                "searching": false,
                "fixedHeader": true
            });
        } else {
            $('#cardTable').DataTable({
                "dom": '<"top"lp>rt<"bottom"lp><"clear">',
                "fixedHeader": true,
                "initComplete": function () {
                    const $bottom = $('#cardTable_wrapper .bottom');
                    $bottom.css({
                        'position': 'relative',
                        'display': 'flex',
                        'align-items': 'center',
                        'justify-content': 'space-between',
                        'min-height': '46px'
                    });
                    $bottom.append(
                        '<button type="button" class="btn btn-primary btn-sm" ' +
                        'style="position: absolute; left: 50%; transform: translateX(-50%);" ' +
                        'onclick="window.scrollTo({ top: 0, behavior: \'smooth\' });">' +
                        '&uarr; Back to Top</button>'
                    );
                }
            });
        }
    });
</script>

</body>
</html>
