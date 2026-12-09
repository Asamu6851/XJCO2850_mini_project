<#include "fragments/header.ftl">

<section class="login-page">
    <div class="login-card register-card">
        <h1>Create an account</h1>
        <p class="muted">Students can sign in straight away. Organisers and teachers are
            checked by a teacher first.</p>

        <#if error??>
            <p class="error">${error}</p>
        </#if>

        <form method="post" action="/register" class="login-form">
            <label>
                <span>Full name</span>
                <input type="text" name="name" value="${values.name!}" maxlength="80" required>
            </label>
            <label>
                <span>Student number</span>
                <input type="text" name="studentNo" value="${values.studentNo!}" inputmode="numeric"
                       autocomplete="username" required>
            </label>
            <label>
                <span>Password</span>
                <input type="password" name="password" minlength="6" autocomplete="new-password" required>
            </label>
            <label>
                <span>I am a</span>
                <select name="role" id="role">
                    <option value="STUDENT" <#if values.role! == "STUDENT">selected</#if>>Student</option>
                    <option value="ORGANIZER" <#if values.role! == "ORGANIZER">selected</#if>>Organiser</option>
                    <option value="TEACHER" <#if values.role! == "TEACHER">selected</#if>>Teacher</option>
                </select>
            </label>
            <label id="club-field">
                <span>Club you organise for</span>
                <input type="text" name="clubName" value="${values.clubName!}" maxlength="80"
                       placeholder="e.g. Robotics Club">
            </label>

            <button type="submit">Create account</button>
        </form>

        <p class="hint">
            Already have an account? <a href="/login">Sign in</a>.
        </p>
    </div>
</section>

<script>
  const roleSelect = document.getElementById("role");
  const clubField = document.getElementById("club-field");
  const clubInput = clubField.querySelector("input");

  // Only organisers need a club. A hidden required field blocks submit without
  // showing anything, so disable it as well as hiding it.
  function syncClubField() {
    const isOrganiser = roleSelect.value === "ORGANIZER";
    clubField.style.display = isOrganiser ? "" : "none";
    clubInput.required = isOrganiser;
    clubInput.disabled = !isOrganiser;
  }

  roleSelect.addEventListener("change", syncClubField);
  syncClubField();
</script>

<#include "fragments/footer.ftl">
