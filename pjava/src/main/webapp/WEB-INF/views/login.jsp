<%@ include file="/WEB-INF/views/_common.jspf" %>
<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Login | Purrecious &amp; Pawsome</title>
<link href="https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;700&family=Nunito:wght@700;800&display=swap" rel="stylesheet">
<link rel="stylesheet" href="${ctx}/assets/css/style.css"></head>
<body>
<div class="auth">
  <div class="form">
    <div class="brand"><img class="logo" src="${ctx}/assets/img/logoPurrecious.jpeg" alt="Purrecious &amp; Pawsome"></div>
    <h1>Welcome Back!</h1>
    <p class="muted">Login to manage your cat's care</p>
    <t:flash/>
    <c:if test="${not empty error}"><div class="alert error">${f:h(error)}</div></c:if>
    <form method="post" action="${ctx}/login"><t:csrf/>
      <div class="field"><label for="email">Email</label><input id="email" type="email" name="email" placeholder="your@email.com" value="${f:h(email)}" required autofocus></div>
      <div class="field"><label for="password">Password</label><input id="password" type="password" name="password" placeholder="Enter your password" required></div>
      <button class="btn block">Login</button>
    </form>
    <p class="muted" style="text-align:center">Don't have an account? <a href="${ctx}/register"><b>Sign up</b></a></p>
    <div class="notice"><b>Demo accounts</b><br>Customer: customer@demo.com / customer123<br>Staff (Admin): staff@purrecious.com / staff123</div>
  </div>
  <div class="art" style="background-image:url('${ctx}/assets/img/catVertical2.jpeg'),linear-gradient(160deg,#c4b5fd,#7c3aed 60%,#4f46e5)"></div>
</div>
</body></html>
