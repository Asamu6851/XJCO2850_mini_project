<#include "fragments/header.ftl">

<section class="login-page">
    <div class="login-card">
        <h1>Sign in</h1>
        <p class="muted">Use your university student number and password.</p>

        <#if error??>
            <p class="error">${error}</p>
        </#if>

        <form method="post" action="/login" class="login-form">
            <input type="hidden" name="next" value="${next!}">
            <label>
                <span>Student number</span>
                <input type="text" name="studentNo" value="${studentNo!}" autocomplete="username"
                       inputmode="numeric" required autofocus>
            </label>
            <label>
                <span>Password</span>
                <input type="password" name="password" autocomplete="current-password" required>
            </label>
            <button type="submit">Sign in</button>
        </form>

        <p class="hint">
            Accounts are issued by the club management office. Contact them if you cannot sign in.
        </p>
    </div>
</section>

<#include "fragments/footer.ftl">
