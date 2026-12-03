<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Customers" active="customers">
<h1>Customers</h1>
<c:if test="${not empty c}">
<form method="post" class="card formcard"><t:csrf/><h2>Edit customer #${c.customerID}</h2>
  <div class="grid g2">
    <div class="field"><label>Full name</label><input name="name" value="${f:h(c.customerName)}" required></div>
    <div class="field"><label>Email</label><input type="email" name="email" value="${f:h(c.customerEmail)}" required></div>
    <div class="field"><label>Phone</label><input name="phone" value="${f:h(c.customerPhone)}" required></div>
    <div class="field"><label>Address</label><input name="address" value="${f:h(c.customerAddress)}"></div>
  </div>
  <div class="field"><label>Reset password</label><input type="password" name="new_password" minlength="6" placeholder="Leave blank to keep the current password"></div>
  <div class="row"><button class="btn">Save changes</button><a class="btn ghost" href="${ctx}/staff/customers">Cancel</a></div>
</form>
</c:if>
<form class="searchbar" action="${ctx}/staff/customers"><input name="q" value="${f:h(q)}" placeholder="Search by name, email or phone…"></form>
<div class="card flush tablewrap"><table>
  <tr><th>ID</th><th>Name</th><th>Email</th><th>Phone</th><th>Address</th><th>Pets</th><th>Bookings</th><th></th></tr>
  <c:forEach var="r" items="${rows}"><tr><td>${f:id('C', r.customerID)}</td><td><b>${f:h(r.customerName)}</b></td><td>${f:h(r.customerEmail)}</td>
    <td>${f:h(r.customerPhone)}</td><td>${f:h(r.customerAddress)}</td><td>${r.pets}</td><td>${r.bookings}</td>
    <td><a class="btn small ghost" href="${ctx}/staff/customers?edit=${r.customerID}">Edit</a></td></tr></c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="8" class="empty">No customers found.</td></tr></c:if>
</table></div>
</t:layout>
