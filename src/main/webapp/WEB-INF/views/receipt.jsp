<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Receipt" active="${sessionScope.role == 'staff' ? 'payments' : 'bookings'}">
<div class="receipt">
  <div class="top"><h2>🐾 Purrecious &amp; Pawsome</h2><small>Official Payment Receipt</small></div>
  <div class="meta"><div><small>Receipt No.</small><br><b style="font-family:monospace">RCP-${f:id('', b.paymentID)}</b></div>
    <div style="text-align:right"><small>Date</small><br><b>${f:dateLong(b.paymentDate)}</b></div></div>
  <div style="padding:.5rem 0">
    <div class="kv"><span>Service</span><span>${f:h(b.serviceName)}</span></div>
    <div class="kv"><span>Customer</span><span>${f:h(b.customerName)}</span></div>
    <div class="kv"><span>Pet</span><span>${f:h(b.petName)}</span></div>
    <div class="kv"><span>Branch</span><span>${f:h(b.outletName)}</span></div>
    <div class="kv"><span>Check-in</span><span>${f:dateIso(b.checkInDate)}</span></div>
    <c:if test="${not empty b.checkOutDate}"><div class="kv"><span>Check-out</span><span>${f:dateIso(b.checkOutDate)}</span></div></c:if>
    <div class="kv"><span>Payment Method</span><span>${f:h(b.paymentMethod)}</span></div>
  </div>
  <div class="tot"><b>TOTAL PAID</b><b>${f:money(b.totalAmount)}</b></div>
  <div class="paid">✓ PAID — ${b.bookingStatus.toUpperCase()}</div>
  <p style="text-align:center;padding:0 1.2rem 1.2rem"><small>Thank you for choosing Purrecious &amp; Pawsome!<br>For enquiries: ${f:h(b.outletPhone)}</small></p>
</div>
<div class="row noprint" style="justify-content:center;margin-top:1.2rem">
  <button class="btn ghost" onclick="window.print()">🖨 Print Receipt</button><a class="btn" href="${ctx}${home}">Dashboard →</a>
</div>
</t:layout>
