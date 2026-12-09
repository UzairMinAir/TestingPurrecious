<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Book a Service" active="book">
<div class="wrap-narrow">
<h1>Book a Service</h1>
<c:if test="${not empty error}"><div class="alert error">${f:h(error)}</div></c:if>
<c:choose>
<c:when test="${not hasPets}">
  <div class="card empty">Add your cat first so we know who we're caring for.<br><br><a class="btn" href="${ctx}/customer/pet-form">+ Add Pet</a></div>
</c:when>
<c:otherwise>
<div class="steps" id="steps">
  <div data-n="1">Service</div><div data-n="2">Pet</div><div data-n="3">Location &amp; Time</div><div data-n="4">Summary</div>
</div>
<form method="post" action="${ctx}/customer/book" id="bookForm"><t:csrf/>
  <input type="hidden" name="service_id" id="f_service"><input type="hidden" name="pet_id" id="f_pet"><input type="hidden" name="schedule_id" id="f_schedule">

  <section data-step="1">
    <h2>Select Service</h2><p class="muted">Choose the type of care for your cat</p>
    <div class="seg"><button type="button" data-type="Boarding" class="on">Boarding</button><button type="button" data-type="Grooming">Grooming</button></div>
    <div id="serviceList"></div>
  </section>
  <section data-step="2" hidden>
    <h2>Select Your Cat</h2><p class="muted">Which pet is this booking for?</p>
    <div class="grid g2" id="petList"></div>
  </section>
  <section data-step="3" hidden>
    <h2>Location &amp; Schedule</h2>
    <p class="muted">Choose a branch</p><div id="outletList"></div>
    <div class="field"><label for="f_slot">Check-in date &amp; time</label><select id="f_slot"></select></div>
    <div class="field" id="outWrap"><label for="f_out">Check-out date</label><input type="date" name="check_out" id="f_out"></div>
  </section>
  <section data-step="4" hidden>
    <h2>Booking Summary</h2>
    <div class="card flush" id="summary"></div>
    <p class="hint">Next you'll choose a payment method to confirm the booking.</p>
  </section>

  <div class="alert error" id="stepError" hidden></div>
  <div class="wiz-nav"><button type="button" class="btn ghost" id="backBtn" hidden>Back</button><button type="button" class="btn" id="nextBtn">Next</button></div>
</form>
<script>
window.BOOK = { services: ${servicesJson}, pets: ${petsJson}, outlets: ${outletsJson}, schedules: ${schedulesJson}, pre: { service: ${preService}, pet: ${prePet} } };
</script>
<script src="${ctx}/assets/js/book.js?v=service-data-fix"></script>
</c:otherwise>
</c:choose>
</div>
</t:layout>
