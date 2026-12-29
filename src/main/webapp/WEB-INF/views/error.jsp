<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>系统错误 · 湖畔林语后勤管理平台</title>
  <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/vendor/bootstrap/css/bootstrap.min.css">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/main.css">
</head>
<body class="hl-error-page">
  <div class="text-center">
    <div class="hl-error-code">500</div>
    <h4 class="mt-2">系统开小差了</h4>
    <p class="text-secondary">请稍后重试；若问题持续，请联系系统管理员（服务热线 0792-8888666）。</p>
    <div class="mt-4">
      <a class="btn btn-primary" href="${pageContext.request.contextPath}/index.html"><i class="bi bi-house-door me-1"></i>回到首页</a>
    </div>
  </div>
</body>
</html>