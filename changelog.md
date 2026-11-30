Dependencies
- Requires NeoForge 21.1.265 or newer
- Works with Create 6.0.10 and 6.0.11; versions older than 6.0.10 are no longer supported
- MixinExtras is no longer bundled: NeoForge already provides it

Fixes
- Factory Gauge connections coming from the east or south edge of the render bounds no longer disappear too early
- Factory Gauge and Chain Conveyor render bounds now update when a connection is replaced by another one, not only when the number of connections changes
- Factory Gauge render bounds include every connection line the gauge draws, also the ones added by other mods such as Deployer
- Belt segments other than the first one keep a one-block render bound instead of a box as long as the whole belt

Performance
- Frog Ports compute their render bounds once per target instead of looking up the chain position twice every frame
- Weighted Ejectors are no longer rendered everywhere in the loaded world: their render bounds now cover the ejector and the flight path of the launched items
- Curved tracks and Schematicannons are no longer rendered everywhere in the loaded world: their render bounds now cover the curves and the flight path of the launched blocks

New
- Client config (`config/smart_bounds-client.toml`) to turn off the smaller render bounds for each block type
