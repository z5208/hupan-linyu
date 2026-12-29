<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>403 无权访问 · 湖畔林语后勤管理平台</title>
  <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/assets/images/favicon.svg">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/vendor/bootstrap/css/bootstrap.min.css">
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/main.css">
</head>
<body class="hl-error-page">
  <div class="text-center">
    <div class="hl-error-code">403</div>
    <h4 class="mt-2">无权访问该页面</h4>
    <p class="text-secondary">当前角色没有访问此页面的权限，请切换账号或返回。</p>
    <div class="mt-4">
      <a class="btn btn-primary" href="javascript:history.back()"><i class="bi bi-arrow-left me-1"></i>返回上一页</a>
      <a class="btn btn-outline-light ms-2" href="${pageContext.request.contextPath}/index.html">回到首页</a>
    </div>
  </div>
</body>
</html>