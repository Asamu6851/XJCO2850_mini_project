<#include "fragments/header.ftl">

<section class="page-head">
    <div>
        <h1>Sign in</h1>
        <p class="muted">This is a demo login. Pick an account - there is no password.</p>
    </div>
</section>

<#if error??>
    <p class="error">${error}</p>
</#if>

<div class="accounts">
    <#list users as u>
        <form method="post" action="/login" class="account">
            <input type="hidden" name="studentNo" value="${u.studentNo}">
            <button type="submit">
                <strong>${u.name}</strong>
                <span>${u.role} &middot; ${u.studentNo}</span>
            </button>
        </form>
    </#list>
</div>

<#include "fragments/footer.ftl">
