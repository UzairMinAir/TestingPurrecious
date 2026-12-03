<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Booking" active="bookings">
<div class="wrap-narrow">
  <a href="${ctx}/customer/bookings">← All bookings</a>
  <h1 style="margin-top:.5rem">Booking ${f:id('BK', b.bookingID)} ${f:badge(b.bookingStatus)}</h1>
  <div class="card flush" style="margin:1rem 0">
    <div class="sumline"><span>Cat</span><span>${f:h(b.petName)} (${f:h(b.breed)})</span></div>
    <div class="sumline"><span>Service</span><span>${f:h(b.serviceName)} (${b.serviceType})</span></div>
    <div class="sumline"><span>Branch</span><span>${f:h(b.outletName)}<br><small>${f:h(b.outletPhone)}</small></span></div>
    <div class="sumline"><span>Check-in</span><span>${f:date(b.checkInDate)}, ${f:time(b.startTime)}</span></div>
    <c:if test="${not empty b.checkOutDate}"><div class="sumline"><span>Check-out</span><span>${f:date(b.checkOutDate)}</span></div></c:if>
    <div class="sumline"><span>Booked on</span><span>${f:datetime(b.bookingDate)}</span></div>
    <div class="sumline"><span>Payment</span><span>${f:badge(b.paymentStatus)} ${f:h(b.paymentMethod)}</span></div>
    <div class="sumline total"><span>Total Amount</span><span>${f:money(b.totalAmount)}</span></div>
  </div>
  <div class="row">
    <c:if test="${b.paymentStatus == 'Pending' and b.bookingStatus == 'Pending'}"><a class="btn" href="${ctx}/customer/payment?id=${b.bookingID}">Pay now</a></c:if>
    <c:if test="${b.paymentStatus == 'Paid'}"><a class="btn ghost" href="${ctx}/receipt?booking=${b.bookingID}">View receipt</a></c:if>
    <c:if test="${b.bookingStatus == 'Pending' or b.bookingStatus == 'Confirmed'}">
      <form method="post" data-confirm="Cancel this booking?"><t:csrf/><input type="hidden" name="action" value="cancel"><button class="btn danger">Cancel booking</button></form>
    </c:if>
  </div>
</div>
</t:layout>
