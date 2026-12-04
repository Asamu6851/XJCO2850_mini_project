<#include "fragments/header.ftl">

<section class="page-head">
    <div>
        <h1>My sign-ups</h1>
        <p class="muted">Everything you joined, in date order.</p>
    </div>
</section>

<#if notice?has_content>
    <#if notice == "cancelled">
        <p class="ok">Your sign-up was cancelled.</p>
    </#if>
</#if>

<#if registrations?size == 0>
    <div class="empty">
        <p>You have not signed up for anything yet.</p>
        <a href="/activities">Browse activities</a>
    </div>
<#else>
    <div class="rows">
        <#list registrations as item>
            <article class="row">
                <div class="row-main">
                    <span class="club">${item.clubName}</span>
                    <h2><a href="/activities/${item.activity.id}">${item.activity.title}</a></h2>
                    <p class="meta">${item.activity.startTime} &middot; ${item.activity.location}</p>
                </div>
                <div class="row-side">
                    <#if item.activity.status == "CANCELLED">
                        <span class="badge full">Cancelled by the organiser</span>
                    <#else>
                        <span class="badge">Signed up ${item.createdAt}</span>
                    </#if>
                    <a class="quiet small" href="/my/registrations/${item.id}/calendar.ics">Add to calendar</a>
                    <form method="post" action="/registrations/${item.id}/cancel">
                        <button type="submit" class="secondary">Cancel</button>
                    </form>
                </div>
            </article>
        </#list>
    </div>
</#if>

<#include "fragments/footer.ftl">
