<%@ tag language="java" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="f" uri="http://purrecious/fn" %>
<c:if test="${not empty sessionScope.flash}">
  <div class="alert ${sessionScope.flash[1]}">${f:h(sessionScope.flash[0])}</div>
  <c:remove var="flash" scope="session"/>
</c:if>
