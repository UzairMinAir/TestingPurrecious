<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Bookings" active="bookings">
<h1>Bookings</h1>
<form class="row searchbar" action="${ctx}/staff/bookings"><input style="flex:1;min-width:200px" name="q" value="${f:h(q)}" placeholder="Search by customer, pet, service or booking number">
  <select name="status" style="width:auto" onchange="this.form.submit()"><option value="">All statuses</option>
    <c:forEach var="s" items="${statuses}"><option ${status == s ? 'selected' : ''}>${s}</option></c:forEach></select></form>
<div class="card flush tablewrap"><table>
  <tr><th>Booking</th><th>Customer</th><th>Pet</th><th>Service</th><th>Outlet</th><th>Check-in</th><th>Check-out</th><th>Amount</th><th>Payment</th><th>Status</th><th>Update</th></tr>
  <c:forEach var="r" items="${rows}"><tr>
    <td>${f:id('BK', r.bookingID)}</td><td><b>${f:h(r.customerName)}</b></td><td>${f:h(r.petName)}</td><td>${f:h(r.serviceName)}</td><td>${f:h(r.outletName)}</td>
    <td>${f:date(r.checkInDate)}</td><td>${f:date(r.checkOutDate)}</td><td>${f:money(r.totalAmount)}</td><td>${f:badge(r.paymentStatus)}</td><td>${f:badge(r.bookingStatus)}</td>
    <td><c:choose><c:when test="${r.bookingStatus != 'Cancelled'}">
      <form method="post" class="actions booking-update" data-confirm="Update this booking's status?"><t:csrf/><input type="hidden" name="booking_id" value="${r.bookingID}">
        <select name="newStatus" data-current="${f:h(r.bookingStatus)}" style="padding:.3rem"><c:forEach var="s" items="${statuses}"><option ${r.bookingStatus == s ? 'selected' : ''}>${s}</option></c:forEach></select>
        <button type="submit" class="btn small" hidden>Save</button></form></c:when><c:otherwise><small>—</small></c:otherwise></c:choose></td></tr></c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="11" class="empty">No bookings found.</td></tr></c:if>
</table></div>
<script>
document.querySelectorAll('.booking-update').forEach(form => {
  const status = form.querySelector('[name="newStatus"]');
  const save = form.querySelector('button[type="submit"]');
  status.addEventListener('change', () => {
    save.hidden = status.value === status.dataset.current;
  });
});
</script>
</t:layout>
