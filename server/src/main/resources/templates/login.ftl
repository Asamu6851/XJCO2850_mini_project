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
            Demo accounts: <strong>20210001</strong> (student), <strong>20200002</strong> (organiser),
            <strong>T0001</strong> (teacher). Password for all three: <strong>123456</strong>.
        </p>
    </div>
</section>

<#include "fragments/footer.ftl">
