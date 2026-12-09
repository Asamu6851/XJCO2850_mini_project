<#include "fragments/header.ftl">

<#if notice?? && notice == "welcome">
    <p class="ok">Welcome. Your account is ready.</p>
</#if>

<section class="page-head">
    <div>
        <h1>Activities</h1>
        <p class="muted">Things happening around campus this month.</p>
    </div>
    <form class="search" method="get" action="/activities">
        <input type="search" name="q" value="${q!}" placeholder="Search by name, place or club">
        <button type="submit">Search</button>
    </form>
</section>

<#if activities?size == 0>
    <div class="empty">
        <#if q?has_content>
            <p>No activity matches &ldquo;${q}&rdquo;.</p>
        <#else>
            <p>No activities yet.</p>
        </#if>
        <a class="quiet" href="/activities">Clear the search</a>
    </div>
<#else>
    <div class="cards">
        <#list activities as item>
            <article class="card">
                <div class="card-top">
                    <span class="club">${item.clubName}</span>
                    <span class="slots">${item.remaining} of ${item.activity.capacity} places left</span>
                </div>
                <h2><a href="/activities/${item.activity.id}">${item.activity.title}</a></h2>
                <p class="meta">${item.activity.startTime} &middot; ${item.activity.location}</p>
                <p class="desc">${item.activity.description}</p>
                <#if item.remaining == 0>
                    <span class="badge full">Full</span>
                </#if>
            </article>
        </#list>
    </div>
</#if>

<#include "fragments/footer.ftl">
