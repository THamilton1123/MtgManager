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
    <h2 style="margin-top: 0; margin-bottom: 20px;">${searchLocation} Search Results (${cards.size()})</h2>

    <div class="table-responsive">
        <table id="cardTable" class="display table table-hover" cellspacing="0" width="100%">
            <thead>
            <tr>
                <c:if test="${searchLocation == 'Your Collection'}">
                    <th>DB ID</th>
                </c:if>
                <th>Card Image</th>
                <th>ScryFall UUID</th>
                <th>Card Name</th>
                <th>Card CMC</th>
                <th>Card Type</th>
                <c:if test="${searchLocation == 'Your Collection'}">
                    <th>Card Quantity</th>
                </c:if>
                <th>Card Rulings</th>
            </tr>
            </thead>
            <tbody>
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
            </tbody>
        </table>
    </div>
</div>

<script type="text/javascript" class="init">
    $(document).ready(function () {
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
    });
</script>

</body>
</html>
