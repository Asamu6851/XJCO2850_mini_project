<#include "fragments/header.ftl">

<section class="page-head">
    <div>
        <h1>Review queue</h1>
        <p class="muted">Activities waiting to be published.</p>
    </div>
</section>

<#if notice?has_content>
    <#if notice == "approved">
        <p class="ok">Activity approved and published.</p>
    <#elseif notice == "rejected">
        <p class="ok">Activity rejected. The organiser will see the reason.</p>
    <#elseif notice == "needreason">
        <p class="error">Please write a reason before rejecting.</p>
    <#elseif notice == "notpending">
        <p class="error">That activity is no longer waiting for review.</p>
    </#if>
</#if>

<#if pending?size == 0>
    <div class="empty">
        <p>Nothing to review right now.</p>
        <a href="/activities">Back to the activity list</a>
    </div>
<#else>
    <div class="review-list">
        <#list pending as item>
            <article class="review-card">
                <div class="card-top">
                    <span class="club">${item.clubName}</span>
                    <span class="slots">${item.signedUp} of ${item.activity.capacity} signed up</span>
                </div>
                <h2>${item.activity.title}</h2>
                <p class="meta">${item.activity.startTime} &middot; ${item.activity.location}</p>
                <p class="desc">${item.activity.description}</p>

                <dl class="facts">
                    <div>
                        <dt>Organiser</dt>
                        <dd>${item.organiser}</dd>
                    </div>
                    <div>
                        <dt>Requirements</dt>
                        <dd>${item.activity.requirements}</dd>
                    </div>
                    <div>
                        <dt>Sign-up closes</dt>
                        <dd>${item.activity.deadline}</dd>
                    </div>
                </dl>

                <div class="review-actions">
                    <form method="post" action="/activities/${item.activity.id}/review">
                        <input type="hidden" name="decision" value="approve">
                        <button type="submit">Approve</button>
                    </form>

                    <form method="post" action="/activities/${item.activity.id}/review" class="reject">
                        <input type="hidden" name="decision" value="reject">
                        <input type="text" name="reason" placeholder="Why is it rejected?" maxlength="160">
                        <button type="submit" class="secondary">Reject</button>
                    </form>
                </div>
            </article>
        </#list>
    </div>
</#if>

<#include "fragments/footer.ftl">
