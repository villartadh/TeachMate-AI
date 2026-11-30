# Request deadline checkpoint
Run 46362065351 at 4227875 passed full engineering gate. Added absolute ten-second request body read deadline, cancellation and HTTP 408; regression tests use a stalled stream and verify cancellation and lock release. CI pending. Main unchanged. Provider timeout, deployment authentication and distributed limits remain open.
