<%@ tag language="java" pageEncoding="UTF-8" body-content="scriptless" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" required="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="f" uri="http://purrecious/fn" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="role" value="${sessionScope.role}"/>
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${f:h(title)} | Purrecious &amp; Pawsome</title>
<link href="https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;700&family=Nunito:wght@700;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${ctx}/assets/css/style.css?v=bookings-save-on-change">
</head>
<body class="${role}">
<c:choose>
<c:when test="${role == 'staff'}">
<div class="shell">
  <aside class="sidebar" id="sidebar">
    <a class="brand" href="${ctx}/staff/dashboard"><img class="logo" src="${ctx}/assets/img/logoPurrecious.jpeg" alt="Purrecious &amp; Pawsome"></a>
    <div class="me"><div class="avatar">${f:initial(sessionScope.name)}</div><div><b>${f:h(sessionScope.name)}</b><small>${f:h(sessionScope.position)}</small></div></div>
    <nav>
      <a href="${ctx}/staff/dashboard" class="${active == 'dashboard' ? 'on' : ''}">Dashboard</a>
      <a href="${ctx}/staff/customers" class="${active == 'customers' ? 'on' : ''}">Customers</a>
      <a href="${ctx}/staff/pets" class="${active == 'pets' ? 'on' : ''}">Pets</a>
      <a href="${ctx}/staff/bookings" class="${active == 'bookings' ? 'on' : ''}">Bookings</a>
      <a href="${ctx}/staff/schedules" class="${active == 'schedules' ? 'on' : ''}">Schedules</a>
      <a href="${ctx}/staff/payments" class="${active == 'payments' ? 'on' : ''}">Payments</a>
      <a href="${ctx}/staff/services" class="${active == 'services' ? 'on' : ''}">Services</a>
      <a href="${ctx}/staff/outlets" class="${active == 'outlets' ? 'on' : ''}">Outlets</a>
      <c:if test="${sessionScope.access == 'Admin'}"><a href="${ctx}/staff/staff-accounts" class="${active == 'staff' ? 'on' : ''}">Staff accounts</a></c:if>
    </nav>
    <a class="logout" href="${ctx}/logout">Log out</a>
  </aside>
  <div class="content">
    <div class="mobilebar"><button class="menu-btn" id="menuBtn" aria-label="Menu">☰</button><b>Staff Operations</b></div>
    <main class="page">
      <t:flash/>
      <jsp:doBody/>
    </main>
  </div>
</div>
</c:when>
<c:otherwise>
<header class="topbar">
  <button class="menu-btn" id="menuBtn" aria-label="Menu">☰</button>
  <a class="brand" href="${ctx}/customer/dashboard"><img class="logo" src="${ctx}/assets/img/logoPurrecious.jpeg" alt="Purrecious &amp; Pawsome"></a>
  <nav id="mainNav">
    <a href="${ctx}/customer/dashboard" class="${active == 'dashboard' ? 'on' : ''}">Dashboard</a>
    <a href="${ctx}/customer/pets" class="${active == 'pets' ? 'on' : ''}">My Cats</a>
    <a href="${ctx}/customer/book" class="${active == 'book' ? 'on' : ''}">Book Now</a>
    <a href="${ctx}/customer/bookings" class="${active == 'bookings' ? 'on' : ''}">My Bookings</a>
    <a href="${ctx}/customer/services" class="${active == 'services' ? 'on' : ''}">Services</a>
    <a href="${ctx}/customer/account" class="${active == 'account' ? 'on' : ''}">Account</a>
    <a class="only-mobile" href="${ctx}/logout">Log out</a>
  </nav>
  <div class="me"><div class="avatar">${f:initial(sessionScope.name)}</div>
    <div class="hide-sm"><b>Hi, ${f:h(f:firstWord(sessionScope.name))}</b><small>Welcome back!</small></div>
    <a class="btn small ghost hide-sm" href="${ctx}/logout">Log out</a></div>
</header>
<main class="page">
  <t:flash/>
  <jsp:doBody/>
</main>
</c:otherwise>
</c:choose>
<script src="${ctx}/assets/js/app.js"></script>
</body>
</html>
