<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Schedules" active="schedules">
<div class="row between" style="margin-bottom:1rem"><h1>Schedules</h1><a class="btn" href="${ctx}/staff/schedules?new=1">+ Create Schedule</a></div>
<c:if test="${showForm}">
<form method="post" class="card formcard"><t:csrf/><input type="hidden" name="id" value="${empty s ? 0 : s.scheduleID}">
  <h2>${empty s ? 'Create schedule' : 'Update schedule'}</h2>
  <div class="grid g3">
    <div class="field"><label>Outlet</label><select name="outletID"><c:forEach var="o" items="${outlets}"><option value="${o.outletID}" ${s.outletID == o.outletID ? 'selected' : ''}>${f:h(o.outletName)}</option></c:forEach></select></div>
    <div class="field"><label>Date</label><input type="date" name="scheduleDate" value="${empty s ? '' : f:dateIso(s.scheduleDate)}" required></div>
    <div class="field"><label>Total slots</label><input type="number" name="totalSlot" min="1" value="${empty s ? 5 : s.totalSlot}" required></div>
    <div class="field"><label>Start time</label><input type="time" name="startTime" value="${empty s ? '09:00' : f:timeInput(s.startTime)}" required></div>
    <div class="field"><label>End time</label><input type="time" name="endTime" value="${empty s ? '12:00' : f:timeInput(s.endTime)}" required></div>
  </div>
  <div class="row"><button class="btn">${empty s ? 'Create schedule' : 'Save changes'}</button><a class="btn ghost" href="${ctx}/staff/schedules">Cancel</a></div>
</form>
</c:if>
<form class="searchbar" action="${ctx}/staff/schedules"><input name="q" value="${f:h(q)}" placeholder="Search by outlet or date…"></form>
<div class="card flush tablewrap"><table>
  <tr><th>Schedule</th><th>Outlet</th><th>Date</th><th>Time slot</th><th>Available slots</th><th>Actions</th></tr>
  <c:forEach var="r" items="${rows}">
  <tr><td>${f:id('SCH', r.scheduleID)}</td><td><b>${f:h(r.outletName)}</b></td><td>${f:date(r.scheduleDate)}</td><td>${f:time(r.startTime)} – ${f:time(r.endTime)}</td>
    <td><div class="row" style="gap:.6rem;flex-wrap:nowrap"><div class="bar" style="flex:1"><i style="width:${empty r.pct ? 0 : r.pct}%"></i></div><b>${r.availableSlot}/${r.totalSlot}</b></div></td>
    <td><div class="actions"><a class="btn small ghost" href="${ctx}/staff/schedules?edit=${r.scheduleID}">Update</a>
      <form method="post" data-confirm="Delete this schedule?"><t:csrf/><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${r.scheduleID}"><button class="btn small danger">Delete</button></form></div></td></tr>
  </c:forEach>
  <c:if test="${empty rows}"><tr><td colspan="6" class="empty">No schedules found.</td></tr></c:if>
</table></div>
</t:layout>
