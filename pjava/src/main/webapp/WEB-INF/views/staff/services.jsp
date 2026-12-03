<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Services" active="services">
<div class="row between" style="margin-bottom:1rem"><h1>Services</h1><a class="btn" href="${ctx}/staff/services?new=1">+ Create Service</a></div>
<c:if test="${showForm}">
<form method="post" class="card formcard"><t:csrf/><input type="hidden" name="id" value="${empty s ? 0 : s.serviceID}"><h2>${empty s ? 'Create service' : 'Update service'}</h2>
  <div class="grid g3">
    <div class="field"><label>Type</label><select name="serviceType" id="stype" ${empty s ? '' : 'disabled'}><option ${curType == 'Boarding' ? 'selected' : ''}>Boarding</option><option ${curType == 'Grooming' ? 'selected' : ''}>Grooming</option></select></div>
    <div class="field"><label>Name</label><input name="serviceName" value="${f:h(s.serviceName)}" required></div>
    <div class="field"><label>Price (RM, per night / session)</label><input type="number" step="0.01" min="0.01" name="price" value="${s.price}" required></div>
    <div class="field"><label>Outlet</label><select name="outletID"><option value="0">All outlets</option><c:forEach var="o" items="${outlets}"><option value="${o.outletID}" ${s.outletID == o.outletID ? 'selected' : ''}>${f:h(o.outletName)}</option></c:forEach></select></div>
  </div>
  <div class="field"><label>Description</label><textarea name="serviceDesc" rows="2">${f:h(s.serviceDesc)}</textarea></div>
  <div class="grid g2" id="boardingFields"><div class="field"><label>Boarding type</label><input name="boardingType" value="${f:h(s.boardingType)}" placeholder="e.g. Standard"></div>
    <div class="field"><label>Room type</label><input name="roomType" value="${f:h(s.roomType)}" placeholder="e.g. Suite"></div></div>
  <div class="grid g2" id="groomingFields"><div class="field"><label>Grooming type</label><input name="groomingType" value="${f:h(s.groomingType)}" placeholder="e.g. Premium"></div>
    <div class="field"><label>Service details</label><input name="serviceDetails" value="${f:h(s.serviceDetails)}" placeholder="What's included"></div></div>
  <div class="row"><button class="btn">Save service</button><a class="btn ghost" href="${ctx}/staff/services">Cancel</a></div>
</form>
<script>
const t = document.getElementById('stype');
function sync() { document.getElementById('boardingFields').hidden = t.value !== 'Boarding'; document.getElementById('groomingFields').hidden = t.value !== 'Grooming'; }
t.addEventListener('change', sync); sync();
</script>
</c:if>
<div class="card flush tablewrap"><table>
  <tr><th>ID</th><th>Name</th><th>Type</th><th>Price</th><th>Outlet</th><th>Managed by</th><th>Actions</th></tr>
  <c:forEach var="r" items="${rows}"><tr><td>${f:id('SRV', r.serviceID)}</td><td><b>${f:h(r.serviceName)}</b><br><small>${f:h(r.serviceDesc)}</small></td>
    <td><span class="badge ${r.serviceType == 'Boarding' ? 'green' : 'blue'}">${r.serviceType}</span></td><td>${f:money(r.price)}</td>
    <td>${empty r.outletName ? 'All outlets' : f:h(r.outletName)}</td><td>${empty r.staffName ? '—' : f:h(r.staffName)}</td>
    <td><div class="actions"><a class="btn small ghost" href="${ctx}/staff/services?edit=${r.serviceID}">Update</a>
      <form method="post" data-confirm="Delete this service?"><t:csrf/><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${r.serviceID}"><button class="btn small danger">Delete</button></form></div></td></tr></c:forEach>
</table></div>
</t:layout>
