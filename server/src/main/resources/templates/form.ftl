<#include "fragments/header.ftl">

<p class="back"><a href="/activities">&larr; All activities</a></p>

<section class="page-head">
    <div>
        <h1>${heading}</h1>
        <p class="muted">Everything marked with a star is required. The teacher sees the
            activity only after you save it.</p>
    </div>
</section>

<#if error??>
    <p class="error">${error}</p>
</#if>

<form class="form" method="post" action="${action}">
    <label>
        <span>Title *</span>
        <input type="text" name="title" value="${values.title!}" maxlength="120" required>
    </label>

    <label>
        <span>Description</span>
        <textarea name="description" rows="4">${values.description!}</textarea>
    </label>

    <div class="form-row">
        <label>
            <span>Location *</span>
            <input type="text" name="location" value="${values.location!}" maxlength="120" required>
        </label>
        <label>
            <span>Capacity *</span>
            <input type="number" name="capacity" value="${values.capacity!}" min="1" max="500" required>
        </label>
    </div>

    <label>
        <span>Who can join / what to bring</span>
        <input type="text" name="requirements" value="${values.requirements!}" maxlength="160">
    </label>

    <div class="form-row">
        <label>
            <span>Sign-up deadline *</span>
            <input type="datetime-local" name="deadline" value="${values.deadline!}" required>
        </label>
        <label>
            <span>Starts *</span>
            <input type="datetime-local" name="startTime" value="${values.startTime!}" required>
        </label>
    </div>

    <div class="form-actions">
        <button type="submit">Save and send for review</button>
        <a class="quiet" href="/activities">Cancel</a>
    </div>
</form>

<#include "fragments/footer.ftl">
