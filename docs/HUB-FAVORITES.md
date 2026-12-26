# Import CCC Hub favorites

Apps configured for a CCC Hub event can optionally import favorites from that event's Hub. This is a
one-way import from the Hub to the app, not two-way synchronization.

## Connect your account

1. In the Hub's API token settings, create a personal API token with only `read_public` and
   `read_favorites` enabled. The app provides a link to the settings page for its event.
2. In the app, open **Settings > Hub favorites** and enter the token.

Keep the token private. The app stores it encrypted using Android Keystore and excludes it from
device backups.
Tokens are stored separately for each configured Hub API URL. When an app changes to another event,
connect again with a token for that event.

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
