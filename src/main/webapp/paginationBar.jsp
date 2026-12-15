<%@include file="taglib.jsp" %>
<c:set var="barPos" value="${param.position}" />
<c:set var="selectId" value="${barPos == 'bottom' ? 'bottomPageSize' : 'topPageSize'}" />
<c:set var="wrapperClass" value="${barPos == 'bottom' ? 'mtg-sticky-bottom-bar mtg-pagination-bar' : ''}" />
<c:set var="wrapperStyle" value="${barPos == 'bottom' ? '' : 'display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; margin-bottom: 12px;'}" />
<c:set var="pagingBaseUrl" value="${pagingServlet}?${baseFilterQuery}&sortField=${sortField}&sortDir=${sortDir}" />

<div class="${wrapperClass}" style="${wrapperStyle}">
    <form action="${pagingServlet}" method="get" class="form-inline" style="margin: 0;">
        <c:forEach items="${paramValues}" var="entry">
            <c:if test="${entry.key != 'page' && entry.key != 'pageSize'}">
                <c:forEach items="${entry.value}" var="val">
                    <input type="hidden" name="<c:out value='${entry.key}'/>" value="<c:out value='${val}'/>">
                </c:forEach>
            </c:if>
        </c:forEach>
        <input type="hidden" name="page" value="1">
        <label for="${selectId}" style="margin-right: 6px;">Show</label>
        <select id="${selectId}" name="pageSize" class="form-control input-sm"
                data-paging-base-url="${pagingBaseUrl}">
            <option value="10" ${pageSize == 10 ? 'selected' : ''}>10</option>
            <option value="25" ${pageSize == 25 ? 'selected' : ''}>25</option>
            <option value="50" ${pageSize == 50 ? 'selected' : ''}>50</option>
            <option value="100" ${pageSize == 100 ? 'selected' : ''}>100</option>
        </select>
        <span style="margin-left: 6px;">entries (Page ${currentPage} of ${totalPages})</span>
    </form>

    <c:if test="${barPos == 'bottom'}">
        <button id="stickyBackToTopBtn" type="button" class="btn btn-primary btn-sm">
            &uarr; Back to Top
        </button>
    </c:if>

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