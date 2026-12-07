# Notes

## Key decisions

- `GET /users/{id}/summary` fetches the user and posts at the same time, then combines them in one JSON response.
- The user is required: a missing user returns `404`, and a failed or invalid user response returns `502`.
- Posts are optional. If the posts request fails or takes longer than 3.5 seconds, the endpoint returns the user with an empty `posts` list and `postsAvailable: false`. This keeps a slow or unreliable posts service from blocking a useful response. A genuinely empty posts list has `postsAvailable: true`.
- Tests cover concurrent requests, successful and empty posts, posts failures and timeouts, user failures, and the HTTP response.

## What I left out

- No retries or cache: both could help reliability, but they add complexity and need clear rules about stale data and load on the upstream services.
- The deadline limits how long the endpoint waits for posts; it does not cancel the underlying HTTP request. The posts read timeout is 4 seconds, so that request may continue briefly after a partial response is returned.

## What I would do next

- Add basic metrics for upstream failures, timeouts, and partial responses.
- Validate that the returned user ID matches the requested ID, and add HTTP-level tests for user `404` and `502` responses.
- Review timeouts and retry policy using real traffic and upstream latency data.

## AI use

- AI helped review the code, simplify the tests, and draft these notes.
- AI did not get everything right at first: the Maven starter names needed fixing, and the test mocks needed proper initialization. I checked the final behavior with the project tests rather than trusting the suggestions alone.
