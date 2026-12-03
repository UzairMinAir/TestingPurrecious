<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Outlets" active="outlets">
<div class="row between" style="margin-bottom:1rem"><h1>Outlets</h1><a class="btn" href="${ctx}/staff/outlets?new=1">+ Create Outlet</a></div>
<c:if test="${showForm}">
<form method="post" class="card formcard"><t:csrf/><input type="hidden" name="id" value="${empty o ? 0 : o.outletID}"><h2>${empty o ? 'Create outlet' : 'Update outlet'}</h2>
  <div class="grid g2">
    <div class="field"><label>Name</label><input name="outletName" value="${f:h(o.outletName)}" required></div>
    <div class="field"><label>Phone</label><input name="outletPhone" value="${f:h(o.outletPhone)}" required></div>
    <div class="field"><label>Email</label><input type="email" name="outletEmail" value="${f:h(o.outletEmail)}" required></div>
    <div class="field"><label>Address</label><input name="outletAddress" value="${f:h(o.outletAddress)}" required></div>
  </div>
  <div class="row"><button class="btn">Save outlet</button><a class="btn ghost" href="${ctx}/staff/outlets">Cancel</a></div>
</form>
</c:if>
<div class="card flush tablewrap"><table>
  <tr><th>ID</th><th>Name</th><th>Address</th><th>Phone</th><th>Email</th><th>Actions</th></tr>
  <c:forEach var="r" items="${rows}"><tr><td>${f:id('OUT', r.outletID)}</td><td><b>${f:h(r.outletName)}</b></td><td>${f:h(r.outletAddress)}</td><td>${f:h(r.outletPhone)}</td><td>${f:h(r.outletEmail)}</td>
    <td><div class="actions"><a class="btn small ghost" href="${ctx}/staff/outlets?edit=${r.outletID}">Update</a>
      <form method="post" data-confirm="Delete this outlet and its schedules?"><t:csrf/><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${r.outletID}"><button class="btn small danger">Delete</button></form></div></td></tr></c:forEach>
</table></div>
</t:layout>
