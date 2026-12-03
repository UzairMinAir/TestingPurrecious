<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="My Bookings" active="bookings">
<div class="row between" style="margin-bottom:1rem"><h1>My Bookings</h1><a class="btn" href="${ctx}/customer/book">+ New booking</a></div>
<div class="card flush tablewrap"><table>
  <tr><th>Booking</th><th>Cat</th><th>Service</th><th>Branch</th><th>Check-in</th><th>Check-out</th><th>Amount</th><th>Status</th><th>Payment</th><th></th></tr>
  <c:forEach var="r" items="${rows}">
  <tr>
    <td>${f:id('BK', r.bookingID)}</td><td><b>${f:h(r.petName)}</b></td><td>${f:h(r.serviceName)}</td><td>${f:h(r.outletName)}</td>
    <td>${f:date(r.checkInDate)}</td><td>${f:date(r.checkOutDate)}</td><td>${f:money(r.totalAmount)}</td>
    <td>${f:badge(r.bookingStatus)}</td><td>${f:badge(r.paymentStatus)}</td>
    <td><a class="btn small ghost" href="${ctx}/customer/booking?id=${r.bookingID}">View</a></td>
  </tr>
  </c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="10" class="empty">No bookings yet.</td></tr></c:if>
</table></div>
</t:layout>
