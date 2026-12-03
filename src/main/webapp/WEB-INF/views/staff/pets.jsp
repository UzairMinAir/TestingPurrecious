<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Pets" active="pets">
<h1>Pets</h1>
<c:if test="${not empty p}">
<c:set var="ro" value="${readonly ? 'disabled' : ''}"/>
<form method="post" class="card formcard"><t:csrf/><h2>${readonly ? 'Pet details' : 'Edit pet'} — ${f:id('PET', p.petID)} (owner: ${f:h(p.customerName)})</h2>
  <div class="grid g3">
    <div class="field"><label>Name</label><input name="petName" value="${f:h(p.petName)}" ${ro} required></div>
    <div class="field"><label>Breed</label><input name="breed" value="${f:h(p.breed)}" ${ro} required></div>
    <div class="field"><label>Vaccination</label><select name="vaccinationStatus" ${ro}><option ${p.vaccinationStatus != 'Overdue' ? 'selected' : ''}>Up to date</option><option ${p.vaccinationStatus == 'Overdue' ? 'selected' : ''}>Overdue</option></select></div>
    <div class="field"><label>Age (years)</label><input type="number" name="age" min="0" value="${p.age}" ${ro}></div>
    <div class="field"><label>Weight (kg)</label><input type="number" step="0.1" name="weight" value="${p.weight}" ${ro}></div>
  </div>
  <div class="field"><label>Notes</label><textarea name="notes" rows="2" ${ro}>${f:h(p.notes)}</textarea></div>
  <div class="row"><c:if test="${not readonly}"><button class="btn">Save changes</button></c:if><a class="btn ghost" href="${ctx}/staff/pets">${readonly ? 'Close' : 'Cancel'}</a></div>
</form>
</c:if>
<form class="searchbar" action="${ctx}/staff/pets"><input name="q" value="${f:h(q)}" placeholder="Search by name, breed or owner…"></form>
<div class="card flush tablewrap"><table>
  <tr><th>Pet ID</th><th>Name</th><th>Owner</th><th>Breed</th><th>Age</th><th>Weight</th><th>Vaccination</th><th>Actions</th></tr>
  <c:forEach var="r" items="${rows}"><tr><td>${f:id('PET', r.petID)}</td><td><b>${f:h(r.petName)}</b></td><td>${f:h(r.customerName)}</td><td>${f:h(r.breed)}</td>
    <td>${r.age} yrs</td><td>${r.weight} kg</td><td>${f:badge(r.vaccinationStatus)}</td>
    <td><div class="actions"><a class="btn small" href="${ctx}/staff/pets?view=${r.petID}">View</a><a class="btn small ghost" href="${ctx}/staff/pets?edit=${r.petID}">Edit</a></div></td></tr></c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="8" class="empty">No pets found.</td></tr></c:if>
</table></div>
</t:layout>
