<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${title!"Campus Clubs"}</title>
    <link rel="stylesheet" href="/static/style.css">
</head>
<body>
<header class="topbar">
    <div class="topbar-inner">
        <a class="brand" href="/activities">Campus Clubs</a>
        <nav class="nav">
            <#if user??>
                <a href="/activities">Activities</a>
            </#if>
            <#if user?? && role == "STUDENT">
                <a href="/my/registrations">My sign-ups</a>
            </#if>
            <#if user?? && role == "ORGANIZER">
                <a href="/my/activities">My activities</a>
                <a href="/activities/new">New activity</a>
            </#if>
            <#if user?? && role == "TEACHER">
                <a href="/review">Review</a>
                <a href="/accounts">Accounts</a>
            </#if>
            <#if user??>
                <span class="who">${user.name}</span>
                <a class="quiet" href="/logout">Sign out</a>
            <#else>
                <a class="quiet" href="/login">Sign in</a>
            </#if>
        </nav>
    </div>
</header>
<main class="container">
