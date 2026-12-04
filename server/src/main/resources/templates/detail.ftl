<#include "fragments/header.ftl">

<p class="back"><a href="/activities">&larr; All activities</a></p>

<#if notice?has_content>
    <#if notice == "joined">
        <p class="ok">You are signed up. See you there.</p>
    <#elseif notice == "already">
        <p class="error">You have already signed up for this one.</p>
    <#elseif notice == "full">
        <p class="error">Sorry, this activity is full.</p>
    <#elseif notice == "closed">
        <p class="error">Sign-up for this activity is closed.</p>
    <#elseif notice == "created">
        <p class="ok">Activity submitted. Students see it after the teacher approves it.</p>
    <#elseif notice == "updated">
        <p class="ok">Changes saved.</p>
    </#if>
</#if>

<#if user?? && (role == "ORGANIZER" || role == "TEACHER")>
    <div class="status">
        <span class="badge">${activity.status}</span>
        <#if activity.rejectReason?has_content>
            <span class="muted">${activity.rejectReason}</span>
        </#if>
        <#if user.id == activity.createdBy>
            <a href="/activities/${activity.id}/edit">Edit</a>
        </#if>
    </div>
</#if>

<article class="detail">
    <span class="club">${clubName}</span>
    <h1>${activity.title}</h1>
    <p class="meta">${activity.startTime} &middot; ${activity.location}</p>
    <p class="desc">${activity.description}</p>

    <dl class="facts">
        <div>
            <dt>When</dt>
            <dd>${activity.startTime}</dd>
        </div>
        <div>
            <dt>Where</dt>
            <dd>${activity.location}</dd>
        </div>
        <div>
            <dt>Requirements</dt>
            <dd>${activity.requirements}</dd>
        </div>
        <div>
            <dt>Places</dt>
            <dd>${signedUp} of ${activity.capacity} taken</dd>
        </div>
        <div>
            <dt>Sign-up closes</dt>
            <dd>${activity.deadline}</dd>
        </div>
    </dl>

    <div class="signup">
        <#if cancelled>
            <p class="error">This activity has been cancelled.</p>
        <#elseif !user??>
            <p class="muted"><a href="/login">Sign in</a> to join this activity.</p>
        <#elseif role == "STUDENT">
            <#if alreadyRegistered>
                <p class="ok">You are signed up for this activity.</p>
                <div class="actions">
                    <a href="/my/registrations">My sign-ups</a>
                    <form method="post" action="/registrations/${registrationId}/cancel">
                        <button type="submit" class="secondary">Cancel sign-up</button>
                    </form>
                </div>
            <#elseif deadlinePassed>
                <p class="muted">Sign-up has closed.</p>
            <#elseif remaining == 0>
                <p class="muted">This activity is full.</p>
            <#else>
                <form method="post" action="/activities/${activity.id}/register">
                    <button type="submit">Sign up</button>
                </form>
            </#if>
        <#else>
            <p class="muted">You are signed in as ${role?lower_case}.</p>
        </#if>
    </div>

    <div class="qr">
        <img src="/activities/${activity.id}/qr.png" alt="QR code for this activity" width="200" height="200">
        <div>
            <h2>Scan to open on your phone</h2>
            <p class="muted">Point a camera at the code. The link opens this page with the
                sign-up button ready, so you can join from the poster.</p>
        </div>
    </div>
</article>

<#include "fragments/footer.ftl">
