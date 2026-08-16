# e4BTA Voice

Proximity voice chat for Better than Adventure! 8.0.1 multiplayer sessions hosted through e4BTA.

## Status

e4BTA Voice is currently an alpha. Microphone loopback, proximity audio, per-player volume controls, and voice groups are implemented. The current transport still needs broader testing with longer multiplayer sessions before a stable release.

## Features

- Positional voice chat with a configurable hearing range
- Push to talk or open microphone mode
- Per player volume controls from 0% to 600%
- Password protected voice groups without distance limits
- Optional communication with players outside your group
- Microphone loopback test and live diagnostics

Press **V** in game to open voice settings. The default push-to-talk key is **B**. Steam Voice uses the recording device selected by Steam or Windows, it does not provide a microphone-selection API.

## Requirements

- Better than Adventure! 8.0.1
- Fabric Loader 0.18.4-bta.11 or newer
- HalpLibe 6.1.4 or newer
- e4BTA 0.5.1 or newer
- Steam running and signed in

Install the same e4BTA Voice jar on the server and every client that uses voice chat. Voice packets travel through the existing Minecraft connection, and the server validates the speaker identity and relays the audio.

## Configuration

Client settings are saved to `config/e4bta-voice.properties`. Individual player volumes are stored separately in `config/e4bta-voice-player-volumes.properties`.

Voice groups last until the server stops. Group passwords are handled by the server and are not stored in plain text.

## Building

Build e4BTA first, then run:

```powershell
..\e4steam-main\gradlew.bat -p . build
```

The compiled jars are written to `build/libs`.

## License

Licensed under the Apache License 2.0. See `LICENSE`.
