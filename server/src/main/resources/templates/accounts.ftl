<#include "fragments/header.ftl">

<section class="page-head">
    <div>
        <h1>Account requests</h1>
        <p class="muted">Organisers and teachers wait here until a teacher approves them.</p>
    </div>
</section>

<#if notice?has_content>
    <#if notice == "approved">
        <p class="ok">Account approved. The person can sign in now.</p>
    <#elseif notice == "rejected">
        <p class="ok">Account rejected. The person will see that when they try to sign in.</p>
    <#elseif notice == "missing">
        <p class="error">That request is no longer waiting for approval.</p>
    </#if>
</#if>

<#if pending?size == 0>
    <div class="empty">
        <p>No account requests right now.</p>
        <a href="/review">Back to the review queue</a>
    </div>
<#else>
    <div class="rows">
        <#list pending as item>
            <article class="row-block">
                <div class="row-head">
                    <div>
                        <span class="club">${item.role}</span>
                        <h2>${item.name}</h2>
                        <p class="meta">
                            Student number ${item.studentNo}
                            <#if item.clubId?has_content>
                                <#list clubs as club>
                                    <#if club.id == item.clubId>&middot; ${club.name}</#if>
                                </#list>
                            </#if>
                        </p>
                    </div>
                    <div class="row-side">
                        <form method="post" action="/accounts/${item.id}/approve">
                            <button type="submit">Approve</button>
                        </form>
                        <form method="post" action="/accounts/${item.id}/reject">
                            <button type="submit" class="secondary">Reject</button>
                        </form>
                    </div>
                </div>
            </article>
        </#list>
    </div>
</#if>

<#include "fragments/footer.ftl">
