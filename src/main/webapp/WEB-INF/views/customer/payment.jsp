<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Payment" active="bookings">
<h1>Payment 💳</h1><p class="muted">Complete payment to confirm your booking</p>
<c:if test="${not empty error}"><div class="alert error">${f:h(error)}</div></c:if>
<form method="post" class="grid g2" style="align-items:start"><t:csrf/>
  <div class="card flush">
    <div class="card-head">Booking Summary</div>
    <div class="sumline"><span>Service</span><span>${f:h(b.serviceName)}</span></div>
    <div class="sumline"><span>Pet</span><span>${f:h(b.petName)}</span></div>
    <div class="sumline"><span>Branch</span><span>${f:h(b.outletName)}</span></div>
    <div class="sumline"><span>Check-in</span><span>${f:dateIso(b.checkInDate)}</span></div>
    <c:if test="${not empty b.checkOutDate}"><div class="sumline"><span>Check-out</span><span>${f:dateIso(b.checkOutDate)}</span></div></c:if>
    <div class="sumline total"><span>Total</span><span>${f:money(b.totalAmount)}</span></div>
  </div>
  <div>
    <h3>Payment Method</h3>
    <c:forEach var="m" items="${methods}" varStatus="vs">
      <label class="opt" style="font-weight:500"><input type="radio" name="method" value="${f:h(m)}" style="width:auto" ${vs.first ? 'required' : ''}> ${f:h(m)}</label>
    </c:forEach>
    <button class="btn block" style="margin-top:.5rem">Pay Now — ${f:money(b.totalAmount)}</button>
    <p class="hint">Demo mode: no real payment is taken.</p>
  </div>
</form>
</t:layout>
