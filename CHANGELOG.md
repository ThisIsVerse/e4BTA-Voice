# Changelog

## 0.1.0-alpha.3

- Added a persistent microphone mute toggle to the voice settings overlay.
- Added a configurable mute hotkey, bound to M by default.
- Kept microphone testing available while muted without sending audio to other players.

## 0.1.0-alpha.2

- Moved the native voice controls into e4BTA's shared options page.
- Updated the minimum e4BTA version to 0.6.0.

## 0.1.0-alpha.1

- Added positional voice chat using Steam Voice capture and decoding.
- Added push-to-talk and open-microphone modes.
- Added an in-game settings overlay and microphone test.
- Added per-player volume controls with player faces.
- Added password-protected voice groups and outside-group audio controls.
- Kept voice active while game menus are open.
- Moved outgoing voice packets onto the Minecraft client thread.
- Added playback recovery when Minecraft recreates its OpenAL context.
