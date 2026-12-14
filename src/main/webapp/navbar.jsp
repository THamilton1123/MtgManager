<%@include file="taglib.jsp" %>
<c:set var="navContainer" value="${not empty param.containerClass ? param.containerClass : 'container'}" />
<c:set var="navCollapseId" value="${not empty param.collapseId ? param.collapseId : 'main-nav'}" />

<!-- Responsive Navigation Bar -->
<nav class="navbar navbar-inverse">
    <div class="${navContainer}">
        <div class="navbar-header">
            <button type="button" class="navbar-toggle collapsed" data-toggle="collapse"
                    data-target="#${navCollapseId}" aria-expanded="false">
                <span class="sr-only">Toggle navigation</span>
                <span class="icon-bar"></span>
                <span class="icon-bar"></span>
                <span class="icon-bar"></span>
            </button>
            <a class="navbar-brand" href="${pageContext.request.contextPath}/">MTG Manager</a>
        </div>

        <div class="collapse navbar-collapse" id="${navCollapseId}">
            <ul class="nav navbar-nav navbar-right">
                <c:if test="${param.showHome == 'true'}">
                    <li><a href="${pageContext.request.contextPath}/">Home</a></li>
                </c:if>
                <c:choose>
                    <c:when test="${empty userName}">
                        <li><a href="${pageContext.request.contextPath}/logIn">Log In</a></li>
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