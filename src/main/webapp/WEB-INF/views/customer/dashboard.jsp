<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Dashboard" active="dashboard">
<h1>Dashboard 🐾</h1>
<div class="grid g4" style="margin:1rem 0">
  <div class="stat s1"><b>${pets}</b><span>Total Pets</span></div>
  <div class="stat s2"><b>${nActive}</b><span>Active Bookings</span></div>
  <div class="stat s3"><b>${groom}</b><span>Grooming Done</span></div>
  <div class="stat s4"><b>${f:money(spent)}</b><span>Total Spending</span></div>
</div>
<div class="card" style="margin-bottom:1rem">
  <h2>Quick Actions</h2>
  <div class="grid g3">
    <a class="quick" href="${ctx}/customer/pet-form"><i style="background:#7c3aed">+</i>Add Pet</a>
    <a class="quick" href="${ctx}/customer/book"><i style="background:#10a37f">📅</i>Book Now</a>
    <a class="quick" href="${ctx}/customer/bookings"><i style="background:#f59e0b">👁</i>My Bookings</a>
  </div>
</div>
<div class="card flush">
  <div class="card-head">📅 Upcoming Booking</div>
  <c:choose>
    <c:when test="${not empty next}">
      <div class="row between" style="padding:1.2rem">
        <div class="row">
          <div class="avatar" style="width:56px;height:56px;border-radius:14px;font-size:1.6rem">🐱</div>
          <div>
            <b>${f:h(next.serviceName)}</b> ${f:badge(next.bookingStatus)}<br>
            <span class="muted">${f:h(next.petName)} · ${f:date(next.checkInDate)}<c:if test="${not empty next.checkOutDate}"> – ${f:date(next.checkOutDate)}</c:if></span><br>
            <small>${f:h(next.outletName)}</small><br>
            <b style="color:var(--p)">${f:money(next.totalAmount)}</b>
          </div>
        </div>
        <a class="btn ghost" href="${ctx}/customer/booking?id=${next.bookingID}">View Details</a>
      </div>
    </c:when>
    <c:otherwise><div class="empty">No upcoming bookings yet. <a href="${ctx}/customer/book">Book a service</a> for your cat.</div></c:otherwise>
  </c:choose>
</div>
</t:layout>
