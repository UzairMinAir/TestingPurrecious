<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="My Cats" active="pets">
<div class="row between" style="margin-bottom:1rem"><h1>My Cats</h1><a class="btn" href="${ctx}/customer/pet-form">+ Add Pet</a></div>
<c:choose>
<c:when test="${empty pets}"><div class="card empty">You haven't added a cat yet. Click <b>Add Pet</b> to register your first one.</div></c:when>
<c:otherwise>
<div class="grid g2">
  <c:forEach var="p" items="${pets}">
  <div class="card cat flush">
    <div class="pic">
      <c:choose>
        <c:when test="${p.petID mod 2 eq 0}"><img src="${ctx}/assets/img/catHorizontal1.jpeg" alt="Cat photo"></c:when>
        <c:otherwise><img src="${ctx}/assets/img/catHorizontal2.jpeg" alt="Cat photo"></c:otherwise>
      </c:choose>
    </div>
    <div class="body">
      <h3>${f:h(p.petName)}</h3>
      <div class="kv"><span>Breed</span><span>${f:h(p.breed)}</span></div>
      <div class="kv"><span>Type</span><span>Cat</span></div>
      <div class="kv"><span>Age</span><span>${p.age} Years</span></div>
      <div class="kv"><span>Weight</span><span>${p.weight} kg</span></div>
      <div class="kv"><span>Vaccination</span><span>${f:h(p.vaccinationStatus)}</span></div>
      <div class="row" style="margin-top:.8rem">
        <a class="btn ghost" style="flex:1" href="${ctx}/customer/pet-form?id=${p.petID}">Edit</a>
        <a class="btn" style="flex:1" href="${ctx}/customer/book?pet=${p.petID}">Book</a>
      </div>
    </div>
  </div>
  </c:forEach>
</div>
</c:otherwise>
</c:choose>
</t:layout>
