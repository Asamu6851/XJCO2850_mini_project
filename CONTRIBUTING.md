# Contributing

Four people, one repo. Keep it simple and keep `main` working.

## Branches

```
main                always builds and can be demoed
feature/<scope>     one feature per branch, branched from main
fix/<scope>         bug fixes
docs/<scope>        documentation
```

Examples: `feature/android-list-detail`, `feature/server-activities-api`,
`fix/server-capacity-check`.

Rules:

- always `git checkout main && git pull` before branching
- never push straight to `main`
- one branch = one thing
- delete the branch after merging

## Commits

```
<type>(<scope>): <short message>
```

Types: `feat`, `fix`, `docs`, `test`, `chore`, `refactor`. Scope is `server`, `android`,
`docs` or `ci`. No full stop at the end.

Examples:

```
feat(server): filter activity list by keyword
fix(android): stop the search box from firing on every keystroke
test(server): cover capacity limit
```

One commit should do one thing. Three to eight commits per PR is normal.

## Pull requests

1. Push the branch.
2. Open a PR using the template.
3. Link the issue it closes (`Closes #12`).
4. Ask someone else to review — see the pairs below.
5. Wait for CI.
6. Squash and merge, then delete the branch.

Review pairs:

| Author | Reviewer |
|---|---|
| Yufeng Qin | Luyang Chen |
| Jiahao Geng | Boyuan Ding |
| Boyuan Ding | Jiahao Geng |
| Luyang Chen | Yufeng Qin |

Nobody merges their own PR without a review. If it is 24 hours before a demo, a verbal
review is fine as long as the PR says "reviewed by X offline".

## Issues

Every PR has an issue. Label it `android`, `server`, `docs` or `bug`. Issues are grouped
into the weekly milestones (`Week 11`, `Week 12`, ...).

## Weekly routine

| When | What |
|---|---|
| Monday | 30 min stand-up, split the week's issues, notes go to the wiki |
| Wednesday | Quick sync, raise blockers |
| Thursday | Open PRs, review each other |
| Friday | Merge, tag `week-NN`, write the portfolio page |

## Things we keep out of git

- `build/`, `.gradle/`, `.idea/`, `local.properties`
- APKs and screen recordings — upload those to the release page instead
- Anyone's local SDK path

## Code style

- Kotlin official formatting, 4 spaces, no tabs.
- Comments explain *why*, not *what*.
- Keep files under ~250 lines; split into another file in the same package if it grows.
- Server: one route file per area (`AuthRoutes.kt`, `WebRoutes.kt`, ...).
- Templates: one `.ftl` per page, everything shared goes in `base.ftl`.
- Keep JavaScript small; if a page needs more than a screen of it, move it to `static/app.js`.

## Tests

- Server: JUnit 4 with `ktor-server-test-host`, put them in `server/src/test/kotlin`.
- Pages: test that the important text shows up for the right role, not the exact HTML.
- A PR that changes behaviour should add or update a test when it is cheap to do so.
