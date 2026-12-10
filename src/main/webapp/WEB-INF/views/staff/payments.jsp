<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Payments" active="payments">
<h1>Payments</h1>
<div class="grid g3" style="margin:1rem 0">
  <div class="stat s2"><b>${f:money(collected)}</b><span>Total Collected</span></div>
  <div class="stat s6"><b>${f:money(pending)}</b><span>Pending</span></div>
  <div class="stat s5"><b>${total}</b><span>Total Records</span></div>
</div>
<form class="searchbar" action="${ctx}/staff/payments"><input name="q" value="${f:h(q)}" placeholder="Search by booking ID or customer"></form>
<div class="card flush tablewrap"><table>
  <tr><th>Payment</th><th>Booking</th><th>Customer</th><th>Method</th><th>Amount</th><th>Status</th><th>Date</th><th>Actions</th></tr>
  <c:forEach var="r" items="${rows}"><tr><td>${f:id('PAY', r.paymentID)}</td><td>${f:id('BK', r.bookingID)}</td><td><b>${f:h(r.customerName)}</b></td>
    <td>${empty r.paymentMethod ? 'Not selected' : f:h(r.paymentMethod)}</td><td><b style="color:var(--p)">${f:money(r.totalAmount)}</b></td><td>${f:badge(r.paymentStatus)}</td>
    <td>${f:date(empty r.paymentDate ? r.bookingDate : r.paymentDate)}</td>
    <td><c:choose><c:when test="${r.paymentStatus == 'Paid' or r.paymentStatus == 'Refund Pending'}"><a class="btn small" href="${ctx}/receipt?booking=${r.bookingID}">Receipt</a></c:when><c:otherwise><small>Not available</small></c:otherwise></c:choose></td></tr></c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="8" class="empty">No payments found.</td></tr></c:if>
</table></div>
</t:layout>
