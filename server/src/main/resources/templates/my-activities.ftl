<#include "fragments/header.ftl">

<section class="page-head">
    <div>
        <h1>My activities</h1>
        <p class="muted">What you posted, and who is coming.</p>
    </div>
    <a class="button-link" href="/activities/new">New activity</a>
</section>

<#if notice?has_content>
    <#if notice == "cancelled">
        <p class="ok">Activity cancelled. Students will see it as cancelled in their list.</p>
    <#elseif notice == "already">
        <p class="error">That activity was already cancelled.</p>
    </#if>
</#if>

<#if rows?size == 0>
    <div class="empty">
        <p>You have not posted anything yet.</p>
        <a href="/activities/new">Create your first activity</a>
    </div>
<#else>
    <div class="rows">
        <#list rows as row>
            <article class="row-block">
                <div class="row-head">
                    <div>
                        <span class="club">${row.clubName}</span>
                        <h2><a href="/activities/${row.activity.id}">${row.activity.title}</a></h2>
                        <p class="meta">
                            ${row.activity.startTime} &middot; ${row.activity.location} &middot;
                            ${row.signedUp} of ${row.activity.capacity} signed up
                        </p>
                    </div>
                    <div class="row-side">
                        <span class="badge">${row.activity.status}</span>
                        <#if row.activity.status != "CANCELLED">
                            <form method="post" action="/activities/${row.activity.id}/cancel">
                                <button type="submit" class="secondary">Cancel</button>
                            </form>
                        </#if>
                    </div>
                </div>

                <#if row.activity.rejectReason?has_content>
                    <p class="error small">Rejected: ${row.activity.rejectReason}</p>
                </#if>

                <#if row.attendees?size == 0>
                    <p class="muted small">Nobody signed up yet.</p>
                <#else>
                    <table class="attendees">
                        <thead>
                        <tr>
                            <th>Name</th>
                            <th>Student no.</th>
                            <th>Signed up</th>
                        </tr>
                        </thead>
                        <tbody>
                        <#list row.attendees as attendee>
                            <tr>
                                <td>${attendee.name}</td>
                                <td>${attendee.studentNo}</td>
                                <td>${attendee.signedUpAt}</td>
                            </tr>
                        </#list>
                        </tbody>
                    </table>
                </#if>
            </article>
        </#list>
    </div>
</#if>

<#include "fragments/footer.ftl">
