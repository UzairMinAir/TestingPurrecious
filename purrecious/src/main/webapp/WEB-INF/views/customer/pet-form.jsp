<%@ include file="/WEB-INF/views/_common.jspf" %>
<c:set var="editing" value="${not empty pet and pet.petID > 0}"/>
<t:layout title="${editing ? 'Edit Cat' : 'Add Cat'}" active="pets">
<div class="wrap-narrow">
  <h1>${editing ? 'Edit cat' : 'Add a cat'}</h1>
  <c:forEach var="er" items="${errors}"><div class="alert error">${f:h(er)}</div></c:forEach>
  <form method="post" class="card"><t:csrf/>
    <input type="hidden" name="id" value="${editing ? pet.petID : 0}">
    <div class="grid g2">
      <div class="field"><label>Name</label><input name="petName" value="${f:h(pet.petName)}" required></div>
      <div class="field"><label>Breed</label><input name="breed" value="${f:h(pet.breed)}" placeholder="e.g. Persian" required></div>
      <div class="field"><label>Age (years)</label><input type="number" name="age" min="0" max="40" value="${empty pet ? 1 : pet.age}" required></div>
      <div class="field"><label>Weight (kg)</label><input type="number" step="0.1" name="weight" min="0.1" max="30" value="${pet.weight}" required></div>
    </div>
    <div class="field"><label>Vaccination</label>
      <select name="vaccinationStatus"><option ${pet.vaccinationStatus != 'Overdue' ? 'selected' : ''}>Up to date</option><option ${pet.vaccinationStatus == 'Overdue' ? 'selected' : ''}>Overdue</option></select></div>
    <div class="field"><label>Notes / special requirements</label><textarea name="notes" rows="3" placeholder="Allergies, medication, behaviour...">${f:h(pet.notes)}</textarea></div>
    <div class="row"><button class="btn">Save cat</button><a class="btn ghost" href="${ctx}/customer/pets">Cancel</a></div>
  </form>
</div>
</t:layout>
