<%@include file="taglib.jsp" %>
<c:set var="title" value="Personal MTG Manager" />

<html>
<c:import url="/head.jsp" />
<body>

<!-- Responsive Navigation Bar -->
<nav class="navbar navbar-inverse">
    <div class="container">
        <div class="navbar-header">
            <button type="button" class="navbar-toggle collapsed" data-toggle="collapse" data-target="#main-nav" aria-expanded="false">
                <span class="sr-only">Toggle navigation</span>
                <span class="icon-bar"></span>
                <span class="icon-bar"></span>
                <span class="icon-bar"></span>
            </button>
            <a class="navbar-brand" href="${pageContext.request.contextPath}/">MTG Manager</a>
        </div>

        <div class="collapse navbar-collapse" id="main-nav">
            <ul class="nav navbar-nav navbar-right">
                <c:choose>
                    <c:when test="${empty userName}">
                        <li><a href="logIn">Log In</a></li>
                    </c:when>
                    <c:otherwise>
                        <li><p class="navbar-text">Welcome, <strong>${userName}</strong></p></li>
                        <li><a href="${pageContext.request.contextPath}/logOut">Log Out</a></li>
                    </c:otherwise>
                </c:choose>
            </ul>
        </div>
    </div>
</nav>

<div class="container">
    <c:choose>
    <c:when test="${empty userName}">
    <div class="jumbotron text-center">
        <h2>Welcome to Personal MTG Manager</h2>
        <p>Search Scryfall, manage your card collection, and check official rulings.</p>
        <a href="logIn" class="btn btn-primary btn-lg">Log In to Get Started</a>
    </div>
    </c:when>
    <c:otherwise>
    <h3>Search Cards</h3>
    <form id="searchForm" action="searchCard">

        <!-- Unified Sticky Top Control Bar -->
        <div class="mtg-filter-box mtg-sticky-bar">
            <!-- Search In -->
            <div class="mtg-bar-section">
                <span class="mtg-bar-label">Search In:</span>
                <label class="mtg-pill">
                    <input type="radio" name="searchTarget" value="collection" checked
                           onchange="document.getElementById('searchForm').action='searchCard';">
                    <span>My Collection</span>
                </label>
                <label class="mtg-pill">
                    <input type="radio" name="searchTarget" value="scryfall"
                           onchange="document.getElementById('searchForm').action='searchScryfall';">
                    <span>Scryfall</span>
                </label>
            </div>

            <!-- Unique -->
            <div class="mtg-bar-section">
                <span class="mtg-bar-label">Unique:</span>
                <label class="mtg-pill">
                    <input type="radio" name="uniqueMode" value="cards" checked>
                    <span>Cards</span>
                </label>
                <label class="mtg-pill">
                    <input type="radio" name="uniqueMode" value="art">
                    <span>Art</span>
                </label>
                <label class="mtg-pill">
                    <input type="radio" name="uniqueMode" value="prints">
                    <span>Prints</span>
                </label>
            </div>

            <!-- Include -->
            <div class="mtg-bar-section">
                <span class="mtg-bar-label">Include:</span>
                <label class="mtg-pill">
                    <input type="checkbox" name="includeExtras" value="true">
                    <span>Extras</span>
                </label>
                <label class="mtg-pill">
                    <input type="checkbox" name="includeVariations" value="true">
                    <span>Variations</span>
                </label>
                <label class="mtg-pill">
                    <input type="checkbox" name="includeMultilingual" value="true">
                    <span>Multilingual</span>
                </label>
            </div>
        </div>

        <div class="mtg-filter-box">
            <div class="row">
                <!-- Left Column: Your 5 Existing Filters -->
                <div class="col-md-6">
                    <!-- Row 1: Card Name -->
                    <div class="form-group">
                        <label for="searchName">Name:</label>
                        <input type="text" class="form-control mtg-input-wide" id="searchName" name="searchName"
                               placeholder="Enter card name">
                    </div>
                    <div class="checkbox" style="margin: 8px 0 15px 0;">
                        <label>
                            <input type="checkbox" name="exactName" value="true"> Exact name?
                        </label>
                    </div>

                    <!-- Row 2: Set Multi-Select Dropdown -->
                    <div class="form-group">
                        <label for="setCodeDropdownBtn">Set:</label>
                        <div class="dropdown" style="max-width: 100%;">
                            <button class="btn btn-default dropdown-toggle mtg-dropdown-wide" type="button" id="setCodeDropdownBtn"
                                    data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                <span id="setCodeBtnText" style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">-- Any Set --</span>
                                <span class="caret"></span>
                            </button>
                            <ul class="dropdown-menu multi-select-menu" aria-labelledby="setCodeDropdownBtn"
                                style="padding: 8px 14px; min-width: 280px; max-width: 90vw; max-height: 300px; overflow-y: auto;">
                                <c:forEach var="set" items="${scryfallSets}">
                                    <li>
                                        <label style="font-weight: normal; cursor: pointer; display: block; margin-bottom: 4px;">
                                            <input type="checkbox" name="setCode" value="${set.setCode}"
                                                   onchange="updateMultiSelectLabel('setCode', 'setCodeBtnText', '-- Any Set --')">
                                            <c:if test="${not empty set.setIconUri}">
                                                <img src="${set.setIconUri}" alt="" style="width: 16px; height: 16px; margin: 0 4px; vertical-align: text-bottom;">
                                            </c:if>
                                                ${set.setName} (${set.setCode.toUpperCase()})
                                        </label>
                                    </li>
                                </c:forEach>
                            </ul>
                        </div>
                    </div>

                    <!-- Row 3: Rarity Multi-Select Dropdown -->
                    <div class="form-group">
                        <label for="rarityDropdownBtn">Rarity:</label>
                        <div class="dropdown" style="max-width: 100%;">
                            <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="rarityDropdownBtn"
                                    data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                <span id="rarityBtnText" style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">-- Any Rarity --</span>
                                <span class="caret"></span>
                            </button>
                            <ul class="dropdown-menu multi-select-menu" aria-labelledby="rarityDropdownBtn"
                                style="padding: 8px 14px; min-width: 220px;">
                                <c:forEach var="r" items="${rarities}">
                                    <li>
                                        <label style="font-weight: normal; cursor: pointer; display: block; margin-bottom: 4px;">
                                            <input type="checkbox" name="rarity" value="${r.toLowerCase()}"
                                                   onchange="updateMultiSelectLabel('rarity', 'rarityBtnText', '-- Any Rarity --')"> ${r}
                                        </label>
                                    </li>
                                </c:forEach>
                            </ul>
                        </div>
                    </div>

                    <!-- Row 4: Rules (Oracle) Text -->
                    <div class="form-group">
                        <label for="oracleText">Rules Text:</label>
                        <input type="text" class="form-control mtg-input-wide" id="oracleText" name="oracleText"
                               placeholder='e.g. "draw a card" or {T}: Add {G}'>
                    </div>

                    <!-- Row 5: Supertype Multi-Select Dropdown -->
                    <div class="form-group">
                        <label for="superTypeDropdownBtn">Supertype:</label>
                        <div class="dropdown" style="max-width: 100%;">
                            <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="superTypeDropdownBtn"
                                    data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                <span id="superTypeBtnText">-- Any Supertype --</span>
                                <span class="caret"></span>
                            </button>
                            <ul class="dropdown-menu multi-select-menu" aria-labelledby="superTypeDropdownBtn"
                                style="padding: 8px 14px; min-width: 220px;">
                                <c:forEach var="st" items="${superTypes}">
                                    <li>
                                        <label style="font-weight: normal; cursor: pointer; display: block; margin-bottom: 4px;">
                                            <input type="checkbox" name="superType" value="${st.toLowerCase()}"
                                                   onchange="updateMultiSelectLabel('superType', 'superTypeBtnText', '-- Any Supertype --')"> ${st}
                                        </label>
                                    </li>
                                </c:forEach>
                            </ul>
                        </div>
                    </div>
                </div>

                <!-- Right Column: Empty slot for your upcoming filters -->
                <div class="col-md-6">
                </div>
            </div>

            <!-- Form Submit Buttons -->
            <div style="margin-top: 20px; padding-top: 15px; border-top: 1px solid #383e48;">
                <button type="submit" name="submit" value="search" class="btn btn-primary">Search</button>
                <button type="submit" name="submit" value="viewAllCollection" class="btn btn-default"
                        onclick="document.getElementById('searchForm').action='searchCard';">
                    View All Collection
                </button>
            </div>
        </div>
    </form>

        <div class="mtg-filter-box">
            <h4>Quick Lookup by Scryfall UUID</h4>
            <form action="searchScryfall" class="form-inline">
                <div class="form-group">
                    <label for="scryfallUuid">By UUID:</label>
                    <input type="text" class="form-control" id="scryfallUuid" name="scryfallUuid"
                           placeholder="Enter card uuid">
                </div>
                <button type="submit" name="submit" value="searchByUuid" class="btn btn-primary">Search</button>
            </form>
        </div>
    </c:otherwise>
    </c:choose>
</div>

<script>
    document.querySelectorAll('.multi-select-menu').forEach(function(menu) {
        menu.addEventListener('click', function(e) {
            e.stopPropagation();
        });
    });

    function updateMultiSelectLabel(inputName, spanId, defaultText) {
        const checked = Array.from(document.querySelectorAll('input[name="' + inputName + '"]:checked'))
            .map(cb => cb.parentElement.textContent.trim());
        document.getElementById(spanId).textContent =
            checked.length > 0 ? checked.join(', ') : defaultText;
    }
</script>

</body>
</html>