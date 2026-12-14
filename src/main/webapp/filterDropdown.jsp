<%@include file="taglib.jsp" %>
<c:set var="itemsList" value="${not empty requestScope[param.itemsAttr] ? requestScope[param.itemsAttr] : applicationScope[param.itemsAttr]}" />
<c:set var="dropdownId" value="${param.group}DropdownBtn" />
<c:set var="chipsId" value="${param.group}Chips" />
<c:set var="menuStyle" value="${not empty param.menuStyle ? param.menuStyle : 'padding: 8px 14px; min-width: 240px; max-height: 280px; overflow-y: auto;'}" />

<div class="form-group">
    <label for="${dropdownId}">${param.label}:</label>
    <div class="mtg-filter-row">
        <div class="dropdown" style="flex-shrink: 0;">
            <button class="btn btn-default dropdown-toggle mtg-dropdown-med" type="button" id="${dropdownId}"
                    data-toggle="dropdown" aria-haspopup="true" aria-expanded="false">
                <span>${param.buttonText}</span>
                <span class="caret"></span>
            </button>
            <ul class="dropdown-menu multi-select-menu" aria-labelledby="${dropdownId}" style="${menuStyle}">
                <c:if test="${param.searchable == 'true'}">
                    <li style="${not empty param.searchLiStyle ? param.searchLiStyle : 'margin-bottom: 6px;'}">
                        <input type="text"
                               <c:if test="${not empty param.searchInputId}">id="${param.searchInputId}"</c:if>
                               class="form-control input-sm"
                               placeholder="${param.searchPlaceholder}">
                    </li>
                </c:if>
                <c:forEach var="item" items="${itemsList}">
                    <c:set var="itemVal" value="${param.lowercaseValue == 'true' ? item.toLowerCase() : item}" />
                    <li <c:if test="${param.searchable == 'true'}">class="filterable-option"</c:if>>
                        <a href="#" class="type-filter-option" data-group="${param.group}"
                           data-value="<c:out value='${itemVal}'/>"
                           <c:if test="${param.includeDataLabel == 'true'}">data-label="<c:out value='${item}'/>"</c:if>
                           style="padding: 4px 8px;">
                            <c:out value="${item}"/>
                        </a>
                    </li>
                </c:forEach>
            </ul>
        </div>
        <div id="${chipsId}" class="type-filter-chip-container"
             style="display: flex; flex-direction: column; align-items: flex-start; gap: 6px; flex: 1; min-width: 0;"></div>
    </div>
</div>