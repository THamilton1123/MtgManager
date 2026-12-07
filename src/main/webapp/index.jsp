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

                    <!-- Row 2: Set (Searchable Dropdown + IS/NOT & AND/OR Chip Builder) -->
                    <div class="form-group">
                        <label for="setCodeDropdownBtn">Set:</label>
                        <div style="display: flex; align-items: flex-start; gap: 12px;">
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle mtg-dropdown-wide" type="button" id="setCodeDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false"
                                        onclick="setTimeout(function(){ document.getElementById('setSearchInput').focus(); }, 50);">
                                    <span>-- Add Set --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu multi-select-menu" aria-labelledby="setCodeDropdownBtn"
                                    style="padding: 8px 14px; min-width: 280px; max-width: 90vw; max-height: 300px; overflow-y: auto;">
                                    <li style="position: sticky; top: 0; background: #fff; z-index: 2; padding-bottom: 6px;">
                                        <input type="text" id="setSearchInput" class="form-control input-sm"
                                               placeholder="Filter sets by name or code..."
                                               oninput="filterDropdownOptions(this)"
                                               onkeydown="if(event.key === 'Enter'){ event.preventDefault(); }">
                                    </li>
                                    <c:forEach var="set" items="${scryfallSets}">
                                        <li class="filterable-option">
                                            <a href="#" class="type-filter-option" data-group="setCode"
                                               data-value="<c:out value='${set.setCode}'/>"
                                               data-label="<c:out value='${set.setName} (${set.setCode.toUpperCase()})'/>"
                                               onclick="addTypeFilterChip('setCode', this.getAttribute('data-value'),
                                                        this.getAttribute('data-label')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:if test="${not empty set.setIconUri}">
                                                    <img src="${set.setIconUri}" alt="" style="width: 16px; height: 16px; margin: 0 4px 0 0; vertical-align: text-bottom;">
                                                </c:if>
                                                <c:out value="${set.setName}"/> (${set.setCode.toUpperCase()})
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>
                            <div id="setCodeChips" class="type-filter-chip-container"
                                 style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px; flex: 1; min-width: 0;"></div>
                        </div>
                    </div>

                    <!-- Row 3: Rarity (IS/NOT & AND/OR Chip Builder) -->
                    <div class="form-group">
                        <label for="rarityDropdownBtn">Rarity:</label>
                        <div style="display: flex; align-items: flex-start; gap: 12px;">
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="rarityDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                    <span>-- Add Rarity --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu multi-select-menu" aria-labelledby="rarityDropdownBtn"
                                    style="padding: 8px 14px; min-width: 220px;">
                                    <c:forEach var="r" items="${rarities}">
                                        <li>
                                            <a href="#" class="type-filter-option" data-group="rarity"
                                               data-value="${r.toLowerCase()}"
                                               data-label="<c:out value='${r}'/>"
                                               onclick="addTypeFilterChip('rarity', this.getAttribute('data-value'),
                                                        this.getAttribute('data-label')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:out value="${r}"/>
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>
                            <div id="rarityChips" class="type-filter-chip-container"
                                 style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px; flex: 1; min-width: 0;"></div>
                        </div>
                    </div>

                    <!-- Row 4: Rules (Oracle) Text -->
                    <div class="form-group">
                        <label for="oracleText">Rules Text:</label>
                        <input type="text" class="form-control mtg-input-wide" id="oracleText" name="oracleText"
                               placeholder='e.g. "draw a card" or {T}: Add {G}'>
                    </div>

                    <!-- Row 5: Supertype (IS/NOT & AND/OR Chip Builder) -->
                    <div class="form-group">
                        <label for="superTypeDropdownBtn">Supertype:</label>
                        <div style="display: flex; align-items: flex-start; gap: 12px;">
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="superTypeDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                    <span>-- Add Supertype --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu multi-select-menu" aria-labelledby="superTypeDropdownBtn"
                                    style="padding: 8px 14px; min-width: 240px; max-height: 280px; overflow-y: auto;">
                                    <c:forEach var="st" items="${superTypes}">
                                        <li>
                                            <a href="#" class="type-filter-option" data-group="superType" data-value="<c:out value='${st}'/>"
                                               onclick="addTypeFilterChip('superType', this.getAttribute('data-value')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:out value="${st}"/>
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>
                            <div id="superTypeChips" class="type-filter-chip-container"
                                 style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px; flex: 1; min-width: 0;"></div>
                        </div>
                    </div>

                    <!-- Row 6: Type (IS/NOT & AND/OR Chip Builder) -->
                    <div class="form-group">
                        <label for="cardTypeDropdownBtn">Type:</label>
                        <div style="display: flex; align-items: flex-start; gap: 12px;">
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="cardTypeDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                    <span>-- Add Type --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu multi-select-menu" aria-labelledby="cardTypeDropdownBtn"
                                    style="padding: 8px 14px; min-width: 240px; max-height: 280px; overflow-y: auto;">
                                    <li style="margin-bottom: 6px;">
                                        <input type="text" class="form-control input-sm" placeholder="Filter types..."
                                               oninput="filterDropdownOptions(this)"
                                               onkeydown="if(event.key === 'Enter'){ event.preventDefault(); }">
                                    </li>
                                    <c:forEach var="ct" items="${cardTypes}">
                                        <li class="filterable-option">
                                            <a href="#" class="type-filter-option" data-group="cardType" data-value="<c:out value='${ct}'/>"
                                               onclick="addTypeFilterChip('cardType', this.getAttribute('data-value')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:out value="${ct}"/>
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>
                            <div id="cardTypeChips" class="type-filter-chip-container"
                                 style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px; flex: 1; min-width: 0;"></div>
                        </div>
                    </div>

                    <!-- Row 7: Subtype (Searchable Dropdown + IS/NOT & AND/OR Chip Builder) -->
                    <div class="form-group">
                        <label for="subTypeDropdownBtn">Subtype:</label>
                        <div style="display: flex; align-items: flex-start; gap: 12px;">
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="subTypeDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false"
                                        onclick="setTimeout(function(){ document.getElementById('subTypeSearchInput').focus(); }, 50);">
                                    <span>-- Add Subtype --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu multi-select-menu" aria-labelledby="subTypeDropdownBtn"
                                    style="padding: 8px 14px; min-width: 260px; max-height: 300px; overflow-y: auto;">
                                    <li style="position: sticky; top: 0; background: #fff; z-index: 2; padding-bottom: 6px;">
                                        <input type="text" id="subTypeSearchInput" class="form-control input-sm"
                                               placeholder="Search 300+ subtypes..."
                                               oninput="filterDropdownOptions(this)"
                                               onkeydown="if(event.key === 'Enter'){ event.preventDefault(); }">
                                    </li>
                                    <c:forEach var="sub" items="${subTypes}">
                                        <li class="filterable-option">
                                            <a href="#" class="type-filter-option" data-group="subType"
                                               data-value="<c:out value='${sub}'/>"
                                               onclick="addTypeFilterChip('subType', this.getAttribute('data-value')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:out value="${sub}"/>
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>
                            <div id="subTypeChips" class="type-filter-chip-container"
                                 style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px; flex: 1; min-width: 0;"></div>
                        </div>
                    </div>

                    <!-- Row 8: Legality & Format (Side-by-Side Paired Selector + IS/NOT & AND/OR Chip Builder) -->
                    <div class="form-group">
                        <label>Legality &amp; Format:</label>
                        <div style="display: flex; align-items: flex-start; gap: 10px; flex-wrap: wrap;">
                            <!-- Legality Dropdown -->
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle" type="button" id="legalityStatusDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                                    <span id="legalityStatusBtnLabel">-- Select Legality --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu" aria-labelledby="legalityStatusDropdownBtn"
                                    style="padding: 6px 10px; min-width: 180px;">
                                    <c:forEach var="status" items="${legalityStatuses}">
                                        <li>
                                            <a href="#"
                                               data-value="${status.toLowerCase().replace(' ', '_')}"
                                               data-label="<c:out value='${status}'/>"
                                               onclick="selectLegalityPart('status', this.getAttribute('data-value'),
                                                        this.getAttribute('data-label')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:out value="${status}"/>
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>

                            <!-- Format Dropdown (Searchable) -->
                            <div class="dropdown" style="flex-shrink: 0;">
                                <button class="btn btn-default dropdown-toggle" type="button" id="legalityFormatDropdownBtn"
                                        data-toggle="dropdown" aria-haspopup="true" aria-expanded="false"
                                        onclick="setTimeout(function()
                                                { document.getElementById('formatSearchInput').focus(); }, 50);">
                                    <span id="legalityFormatBtnLabel">-- Select Format --</span>
                                    <span class="caret"></span>
                                </button>
                                <ul class="dropdown-menu multi-select-menu" aria-labelledby="legalityFormatDropdownBtn"
                                    style="padding: 8px 14px; min-width: 230px; max-height: 280px; overflow-y: auto;">
                                    <li style="position: sticky; top: 0; background: #fff; z-index: 2; padding-bottom: 6px;">
                                        <input type="text" id="formatSearchInput" class="form-control input-sm"
                                               placeholder="Filter formats..."
                                               oninput="filterDropdownOptions(this)"
                                               onkeydown="if(event.key === 'Enter'){ event.preventDefault(); }">
                                    </li>
                                    <c:forEach var="fmtEntry" items="${formats}">
                                        <li class="filterable-option">
                                            <a href="#"
                                               data-value="<c:out value='${fmtEntry.key}'/>"
                                               data-label="<c:out value='${fmtEntry.value}'/>"
                                               onclick="selectLegalityPart('format', this.getAttribute('data-value'),
                                                        this.getAttribute('data-label')); return false;"
                                               style="padding: 4px 8px;">
                                                <c:out value="${fmtEntry.value}"/>
                                            </a>
                                        </li>
                                    </c:forEach>
                                </ul>
                            </div>
                        </div>

                        <!-- Active Legality + Format Chips -->
                        <div id="legalityTermChips" class="type-filter-chip-container"
                             style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px;
                             margin-top: 8px;"></div>
                    </div>
                </div>

                <!-- Right Column: Empty slot for your upcoming filters -->
                <div class="col-md-6">
                </div>
            </div>

            <!-- Form Submit Buttons -->
            <div style="margin-top: 20px; padding-top: 15px; border-top: 1px solid #383e48; display: grid; grid-template-columns: 1fr auto 1fr; align-items: center; gap: 10px;">
                <div style="justify-self: start;">
                    <button type="submit" name="submit" value="viewAllCollection" class="btn btn-default"
                            onclick="document.getElementById('searchForm').action='searchCard';">
                        View All Collection
                    </button>
                </div>
                <div style="display: flex; gap: 8px; justify-self: center;">
                    <button type="submit" name="submit" value="search" class="btn btn-primary">Search</button>
                    <button type="reset" class="btn btn-warning" onclick="resetSearchForm();">Clear</button>
                </div>
                <div></div>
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
    document.querySelectorAll('.multi-select-menu').forEach(menu => {
        menu.addEventListener('click', e => e.stopPropagation());
    });

    function filterDropdownOptions(inputEl) {
        const term = inputEl.value.trim().toLowerCase();
        inputEl.closest('.dropdown-menu').querySelectorAll('li.filterable-option').forEach(li => {
            li.style.display = li.textContent.trim().toLowerCase().includes(term) ? '' : 'none';
        });
    }

    const typeFilterState = {
        setCode: [],
        rarity: [],
        superType: [],
        cardType: [],
        subType: [],
        legalityTerm: []
    };

    const defaultJoinByGroup = {
        setCode: 'OR',
        rarity: 'OR',
        superType: 'AND',
        cardType: 'AND',
        subType: 'AND',
        legalityTerm: 'AND'
    };

    function addTypeFilterChip(group, value, displayLabel) {
        if (!value || !typeFilterState[group]) return;
        const exists = typeFilterState[group].some(item => item.value.toLowerCase() === value.toLowerCase());
        if (exists) return;

        typeFilterState[group].push({
            value: value,
            label: displayLabel || value,
            negated: false,
            join: defaultJoinByGroup[group] || 'AND'
        });
        renderTypeFilterChips(group);
    }

    const pendingLegalityPair = {
        statusValue: null,
        statusLabel: null,
        formatValue: null,
        formatLabel: null
    };

    function resetPendingLegalityPair() {
        pendingLegalityPair.statusValue = null;
        pendingLegalityPair.statusLabel = null;
        pendingLegalityPair.formatValue = null;
        pendingLegalityPair.formatLabel = null;

        const statusLabelEl = document.getElementById('legalityStatusBtnLabel');
        const formatLabelEl = document.getElementById('legalityFormatBtnLabel');
        if (statusLabelEl) statusLabelEl.textContent = '-- Select Legality --';
        if (formatLabelEl) formatLabelEl.textContent = '-- Select Format --';

        const formatSearch = document.getElementById('formatSearchInput');
        if (formatSearch) {
            formatSearch.value = '';
            filterDropdownOptions(formatSearch);
        }
    }

    function selectLegalityPart(partType, value, label) {
        if (!value) return;

        if (partType === 'status') {
            pendingLegalityPair.statusValue = value;
            pendingLegalityPair.statusLabel = label || value;
            document.getElementById('legalityStatusBtnLabel').textContent = pendingLegalityPair.statusLabel;
        } else if (partType === 'format') {
            pendingLegalityPair.formatValue = value;
            pendingLegalityPair.formatLabel = label || value;
            document.getElementById('legalityFormatBtnLabel').textContent = pendingLegalityPair.formatLabel;
            // Close the multi-select-menu dropdown manually since click propagation is stopped on it
            const formatDropdown = document.getElementById('legalityFormatDropdownBtn').closest('.dropdown');
            if (formatDropdown) {
                formatDropdown.classList.remove('open');
            }
        }

        if (pendingLegalityPair.statusValue && pendingLegalityPair.formatValue) {
            const combinedValue = pendingLegalityPair.statusValue + ':' + pendingLegalityPair.formatValue;
            const combinedLabel = pendingLegalityPair.statusLabel + ' in ' + pendingLegalityPair.formatLabel;
            addTypeFilterChip('legalityTerm', combinedValue, combinedLabel);
            resetPendingLegalityPair();
        }
    }

    function toggleTypeNegated(group, index) {
        typeFilterState[group][index].negated = !typeFilterState[group][index].negated;
        renderTypeFilterChips(group);
    }

    function toggleTypeJoin(group, index) {
        const item = typeFilterState[group][index];
        item.join = (item.join === 'AND') ? 'OR' : 'AND';
        renderTypeFilterChips(group);
    }

    function removeTypeFilterChip(group, index) {
        typeFilterState[group].splice(index, 1);
        renderTypeFilterChips(group);
    }

    function createHiddenInput(name, value) {
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        return input;
    }

    function renderTypeFilterChips(group) {
        const container = document.getElementById(group + 'Chips');
        container.innerHTML = '';

        const items = typeFilterState[group];
        items.forEach((item, idx) => {
            const row = document.createElement('div');
            row.style.cssText = 'display:inline-flex; align-items:center; gap:6px; flex-wrap:wrap;';

            if (idx > 0) {
                const joinBtn = document.createElement('button');
                joinBtn.type = 'button';
                joinBtn.className = 'btn btn-xs ' + (item.join === 'OR' ? 'btn-warning' : 'btn-info');
                joinBtn.textContent = item.join;
                joinBtn.title = 'Click to toggle AND / OR';
                joinBtn.onclick = () => toggleTypeJoin(group, idx);
                row.appendChild(joinBtn);
            }

            const chip = document.createElement('span');
            chip.className = 'label ' + (item.negated ? 'label-danger' : 'label-primary');
            chip.style.cssText = 'display:inline-flex; align-items:center; gap:6px; padding:4px 8px; font-size:13px;';

            const negBtn = document.createElement('button');
            negBtn.type = 'button';
            negBtn.className = 'btn btn-xs btn-default';
            negBtn.style.cssText = 'padding:0 5px; font-weight:bold;';
            negBtn.textContent = item.negated ? 'NOT' : 'IS';
            negBtn.title = 'Click to toggle IS / NOT';
            negBtn.onclick = () => toggleTypeNegated(group, idx);

            const labelSpan = document.createElement('span');
            labelSpan.textContent = item.label;

            const removeBtn = document.createElement('button');
            removeBtn.type = 'button';
            removeBtn.className = 'close';
            removeBtn.style.cssText = 'float:none; color:#fff; opacity:0.85; font-size:15px;';
            removeBtn.innerHTML = '&times;';
            removeBtn.title = 'Remove';
            removeBtn.onclick = () => removeTypeFilterChip(group, idx);

            chip.append(
                negBtn,
                labelSpan,
                removeBtn,
                createHiddenInput(group, item.value),
                createHiddenInput(group + 'Negated', item.negated ? 'true' : 'false'),
                createHiddenInput(group + 'Join', idx === 0 ? 'AND' : item.join)
            );

            row.appendChild(chip);
            container.appendChild(row);
        });

        const selectedLower = new Set(items.map(i => i.value.toLowerCase()));
        document.querySelectorAll('.type-filter-option[data-group="' + group + '"]').forEach(opt => {
            const isSelected = selectedLower.has(opt.getAttribute('data-value').toLowerCase());
            opt.style.opacity = isSelected ? '0.45' : '1';
            opt.style.pointerEvents = isSelected ? 'none' : 'auto';
        });
    }

    function resetSearchForm() {
        setTimeout(() => {
            document.getElementById('searchForm').action = 'searchCard';

            document.querySelectorAll('.dropdown-menu input[type="text"]').forEach(input => {
                input.value = '';
                filterDropdownOptions(input);
            });

            Object.keys(typeFilterState).forEach(group => {
                typeFilterState[group] = [];
                renderTypeFilterChips(group);
            });

            resetPendingLegalityPair();
        }, 0);
    }
</script>

</body>
</html>