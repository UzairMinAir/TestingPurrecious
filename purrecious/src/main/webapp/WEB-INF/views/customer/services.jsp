<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Services" active="services">
<h1>Our Services</h1>
<div class="grid g3" style="margin:1rem 0">
<c:forEach var="s" items="${services}">
  <div class="card">
    <span class="badge ${s.serviceType == 'Boarding' ? 'green' : 'blue'}">${s.serviceType}</span>
    <h3 style="margin-top:.5rem">${f:h(s.serviceName)}</h3>
    <p class="muted">${f:h(s.serviceDesc)}</p>
    <b style="color:var(--p)">${f:money(s.price)} <small>/ ${s.serviceType == 'Boarding' ? 'night' : 'session'}</small></b>
    <a class="btn small block" style="margin-top:.8rem" href="${ctx}/customer/book?service=${s.serviceID}">Book this</a>
  </div>
</c:forEach>
</div>
<h2>Branches</h2>
<div class="grid g2" style="margin-bottom:1.5rem">
<c:forEach var="o" items="${outlets}">
  <div class="card"><h3>${f:h(o.outletName)}</h3><p class="muted" style="margin:0">${f:h(o.outletAddress)}<br>📞 ${f:h(o.outletPhone)} · ✉ ${f:h(o.outletEmail)}</p></div>
</c:forEach>
</div>
<h2>Available schedules</h2>
<div class="card flush tablewrap"><table>
  <tr><th>Date</th><th>Time</th><th>Branch</th><th>Slots left</th></tr>
  <c:forEach var="sc" items="${schedules}">
  <tr><td>${f:date(sc.scheduleDate)}</td><td>${f:time(sc.startTime)} – ${f:time(sc.endTime)}</td><td>${f:h(sc.outletName)}</td>
      <td><c:choose><c:when test="${sc.availableSlot > 0}">${sc.availableSlot} / ${sc.totalSlot}</c:when><c:otherwise><span class="badge red">Full</span></c:otherwise></c:choose></td></tr>
  </c:forEach>
  <c:if test="${empty schedules}"><tr><td colspan="4" class="empty">No schedules published yet.</td></tr></c:if>
</table></div>
</t:layout>
