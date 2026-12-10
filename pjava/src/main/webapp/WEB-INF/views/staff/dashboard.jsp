<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Dashboard" active="dashboard">
<h1>Dashboard</h1>
<div class="grid g3" style="margin:1rem 0">
  <div class="stat s5"><b>${nCustomers}</b><span>Total Customers</span></div>
  <div class="stat s2"><b>${nPets}</b><span>Total Pets</span></div>
  <div class="stat s1"><b>${nActive}</b><span>Active Bookings</span></div>
  <div class="stat s4"><b>${nIn}</b><span>Today's Check-ins</span></div>
  <div class="stat s3"><b>${nOut}</b><span>Today's Check-outs</span></div>
  <div class="stat s6"><b>${nPending}</b><span>Pending Payments</span></div>
</div>
<div class="card" style="margin-bottom:1rem"><h2>Quick Actions</h2>
  <div class="row"><a class="btn" href="${ctx}/staff/schedules?new=1">Create Schedule</a><a class="btn" href="${ctx}/staff/bookings">View Bookings</a><a class="btn" href="${ctx}/staff/payments">View Payments</a></div></div>

<h2>Recent bookings</h2>
<div class="card flush tablewrap" style="margin-bottom:1.5rem"><table>
  <tr><th>Booking</th><th>Customer</th><th>Pet</th><th>Service</th><th>Branch</th><th>Check-in</th><th>Status</th></tr>
  <c:forEach var="r" items="${recent}"><tr><td>${f:id('BK', r.bookingID)}</td><td><b>${f:h(r.customerName)}</b></td><td>${f:h(r.petName)}</td>
    <td>${f:h(r.serviceName)}</td><td>${f:h(r.outletName)}</td><td>${f:date(r.checkInDate)}</td><td>${f:badge(r.bookingStatus)}</td></tr></c:forEach>
  <c:if test="${empty recent}"><tr><td colspan="7" class="empty">No bookings yet.</td></tr></c:if>
</table></div>

<h2>Today's Schedule</h2>
<div class="card flush">
  <c:forEach var="t" items="${today}">
  <div class="sumline"><span><b style="color:var(--ink)">${f:time(t.startTime)} to ${f:time(t.endTime)}</b><br><small>${f:h(t.outletName)}</small></span>
    <span style="color:var(--p)">${t.availableSlot}/${t.totalSlot} slots available</span></div>
  </c:forEach>
  <c:if test="${empty today}"><div class="empty">No schedules for today. <a href="${ctx}/staff/schedules?new=1">Create one</a>.</div></c:if>
</div>
</t:layout>
