<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="My Account" active="account">
<div class="wrap-narrow">
  <h1>My Account</h1>
  <c:forEach var="er" items="${errors}"><div class="alert error">${f:h(er)}</div></c:forEach>
  <form method="post" class="card"><t:csrf/>
    <div class="field"><label>Full name</label><input name="name" value="${f:h(c.customerName)}" required></div>
    <div class="grid g2">
      <div class="field"><label>Email</label><input type="email" name="email" value="${f:h(c.customerEmail)}" required></div>
      <div class="field"><label>Phone</label><input name="phone" value="${f:h(c.customerPhone)}" required></div>
    </div>
    <div class="field"><label>Address</label><input name="address" value="${f:h(c.customerAddress)}"></div>
    <div class="field"><label>New password</label><input type="password" name="new_password" minlength="6" placeholder="Leave blank to keep current password"></div>
    <button class="btn">Save changes</button>
  </form>
</div>
</t:layout>
