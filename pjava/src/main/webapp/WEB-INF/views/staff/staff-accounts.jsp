<%@ include file="/WEB-INF/views/_common.jspf" %>
<t:layout title="Staff accounts" active="staff">
<div class="row between" style="margin-bottom:1rem"><h1>Staff accounts</h1><a class="btn" href="${ctx}/staff/staff-accounts?new=1">+ Create Staff</a></div>
<c:if test="${showForm}">
<form method="post" class="card formcard"><t:csrf/><input type="hidden" name="id" value="${empty s ? 0 : s.staffID}"><h2>${empty s ? 'Create staff account' : 'Update staff account'}</h2>
  <div class="grid g3">
    <div class="field"><label>Full name</label><input name="staffName" value="${f:h(s.staffName)}" required></div>
    <div class="field"><label>Email (login)</label><input type="email" name="staffEmail" value="${f:h(s.staffEmail)}" required></div>
    <div class="field"><label>Phone</label><input name="staffPhone" value="${f:h(s.staffPhone)}" required></div>
    <div class="field"><label>Position</label><input name="position" value="${f:h(s.position)}" placeholder="e.g. Groomer" required></div>
    <div class="field"><label>Access level</label><select name="accessLevel"><option ${s.accessLevel != 'Admin' ? 'selected' : ''}>Staff</option><option ${s.accessLevel == 'Admin' ? 'selected' : ''}>Admin</option></select></div>
    <div class="field"><label>Supervisor</label><select name="supervisorID"><option value="0">None</option>
      <c:forEach var="a" items="${all}"><c:if test="${empty s or s.staffID != a.staffID}"><option value="${a.staffID}" ${s.supervisorID == a.staffID ? 'selected' : ''}>${f:h(a.staffName)}</option></c:if></c:forEach></select></div>
  </div>
  <div class="field"><label>Password</label><input type="password" name="password" minlength="6" ${empty s ? 'required' : ''} placeholder="${empty s ? 'At least 6 characters' : 'Leave blank to keep the current password'}"></div>
  <div class="row"><button class="btn">Save account</button><a class="btn ghost" href="${ctx}/staff/staff-accounts">Cancel</a></div>
</form>
</c:if>
<div class="card flush tablewrap"><table>
  <tr><th>ID</th><th>Name</th><th>Email</th><th>Phone</th><th>Position</th><th>Access</th><th>Supervisor</th><th>Actions</th></tr>
  <c:forEach var="r" items="${rows}"><tr><td>${f:id('S', r.staffID)}</td><td><b>${f:h(r.staffName)}</b></td><td>${f:h(r.staffEmail)}</td><td>${f:h(r.staffPhone)}</td>
    <td>${f:h(r.position)}</td><td><span class="badge ${r.accessLevel == 'Admin' ? 'blue' : 'grey'}">${r.accessLevel}</span></td><td>${empty r.supName ? 'None' : f:h(r.supName)}</td>
    <td><div class="actions"><a class="btn small ghost" href="${ctx}/staff/staff-accounts?edit=${r.staffID}">Update</a>
      <c:if test="${r.staffID != sessionScope.uid}"><form method="post" data-confirm="Delete this staff account?"><t:csrf/><input type="hidden" name="action" value="delete"><input type="hidden" name="id" value="${r.staffID}"><button class="btn small danger">Delete</button></form></c:if></div></td></tr></c:forEach>
</table></div>
</t:layout>
