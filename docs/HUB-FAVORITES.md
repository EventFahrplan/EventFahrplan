# Import CCC Hub favorites

The 40C3 app can optionally import favorites from the CCC Hub. This is a one-way import from the Hub
to the app, not two-way synchronization.

## Connect your account

1. In the [40C3 Hub API token settings](https://events.ccc.de/congress/2026/hub/accounts/api_tokens/),
   create a personal API token with only `read_public` and `read_favorites` enabled.
2. In the app, open **Settings > Hub favorites** and enter the token.

Keep the token private. The app stores it encrypted using Android Keystore and excludes it from
device backups.

## How the import works

The app imports favorites when the Favorites screen is initialized and after successful schedule updates,
including unchanged and scheduled background updates. Only Hub events whose GUIDs match sessions
in the app's schedule can be imported.

Matching sessions are added to the app's favorites. Existing app favorites are never removed, and
the app does not change favorites in the Hub. If you remove a favorite only in the app while it is
still a Hub favorite, a later import adds it again.

## Disconnect

Choose **Disconnect** under **Settings > Hub favorites** to remove the locally stored token. Existing
app favorites remain in place. To invalidate the token itself, revoke it separately in the Hub.
