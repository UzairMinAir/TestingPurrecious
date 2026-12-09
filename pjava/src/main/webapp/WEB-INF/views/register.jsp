<%@ include file="/WEB-INF/views/_common.jspf" %>
<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Register | Purrecious &amp; Pawsome</title>
<link href="https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;700&family=Nunito:wght@700;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${ctx}/assets/css/style.css"></head>
<body>
<div class="auth flip">
  <div class="art" style="background-image:url('${ctx}/assets/img/catVertical1.jpeg'),linear-gradient(160deg,#c4b5fd,#7c3aed 60%,#4f46e5)">😺</div>
  <div class="form">
    <div class="brand"><img class="logo" src="${ctx}/assets/img/logoPurrecious.jpeg" alt="Purrecious &amp; Pawsome"></div>
    <h1>Create Account 😺</h1>
    <p class="muted">Join us and give your cat the best care</p>
    <c:forEach var="er" items="${errors}"><div class="alert error">${f:h(er)}</div></c:forEach>
    <form method="post" action="${ctx}/register"><t:csrf/>
      <div class="field"><label for="name">Full Name</label><input id="name" name="name" placeholder="Your full name" value="${f:h(name)}" required></div>
      <div class="field"><label for="email">Email</label><input id="email" type="email" name="email" placeholder="your@email.com" value="${f:h(email)}" required></div>
      <div class="field"><label for="phone">Phone Number</label><input id="phone" name="phone" placeholder="012-3456789" value="${f:h(phone)}" required></div>
      <div class="field"><label for="password">Password</label><input id="password" type="password" name="password" placeholder="Create a password" minlength="6" required></div>
      <button class="btn block">Register</button>
    </form>
    <p class="muted" style="text-align:center">Already have an account? <a href="${ctx}/login"><b>Log in</b></a></p>
  </div>
</div>
</body></html>
