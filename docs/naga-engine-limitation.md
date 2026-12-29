Your project compiles cleanly, with no warnings under -Xlint:all. The main problem is that the engine can't yet support several things the spec needs, and the spec has a few contradictions to settle. I changed nothing in the project, and I didn't launch the game. I decompiled the jar and ran small tests outside your folder.

Engine (naga-engine-v0.2.0.jar)

Blockers for the spec

No mouse wheel: there is no wheel event or listener, so gun switching and Ctrl + scroll zoom can't work.
Tab never arrives: Java's focus traversal swallows it (tested), so there is no hold-Tab scoreboard.
Always exclusive fullscreen: nothing reads Config.WindowMode, and the engine has no windowed option. This makes the roadmap's "test with two clients" impractical on one PC.
No access to the window or canvas: you need it to hide the cursor for the reticle. Frame.getFrames() could work around this and items 1–2.

Bugs

Elements initialise twice: anything added inside a state's init() gets init() called twice but close() once (tested). PlayState.java:34 does this. It's harmless while TopDownShooter.init is empty, but it would open sockets twice.
VSYNC is inverted: VSYNC(false) in App.java:13 skips the code that turns vsync off, while true runs it.
OpenGL is never enabled: the engine sets the flag after Java2D has already read it (tested). It would have to go in the launch command as -Dsun.java2d.opengl=true.
Quitting skips cleanup: exit() never closes the active state, so a host who quits won't notify clients.
Startup errors are hidden: if App.init() throws, the engine prints only null.

Limits to plan around

Ticks are fixed at 60 per second and share a thread with rendering, so a slow frame on the host slows the match for everyone.
Keys can stay stuck down after Alt+Tab, because focus loss isn't handled.
The FPS overlay can't be turned off.
Source
Esc does nothing: PlayState.input() consumes every event, so the engine's Esc-to-quit never runs. For now, Alt+F4 is the way out.
Config is a stub: it has one unused setting and no file loading, and testConfig() is identical to defaultConfig().
Unused code and libraries: nothing uses SVGLoader, Helper, Batik or the 6 MB FlatLaf demo jar. SVGLoader also never closes its file stream.
Phase 0 gaps: there is no git repository, build tool or tests yet. The packages also differ from the roadmap (game.topdown.config and tools, with no net, render or ui).
Spec contradictions
Ammo source: 5.4 says ammo only comes from destructibles, but deaths and discarded guns drop it too.
White outline: 7.3 says white on an opaque player means highlighted, but Speed is also white.
Items outside the FOV: the text says only the dimmed map is visible, but the mockup shows dimmed items there.

Not defined

What happens to the rest of an ammo batch when you hold only one of its categories?
What happens if you pick up a gun category you already hold, or drop your last gun?
Which outline shows when several effects are active?
What happens to extra HP when Health boost ends?
How do instant and throwable bonuses differ on the ground?
Who gets credit for a self-kill?
Can players use menu Respawn at 1 HP to deny a kill?
Mockup and roadmap
Vision: the crate inside the cone casts no shadow, and neither does the right-hand wall. The spec says both block vision.
360° FOV: its icon is active, yet the view is still a cone.
Joining: discovery relies only on UDP broadcast, which some routers and firewalls block. I'd add "join by IP".
Order: the Phase 1 camera depends on gun range, but guns arrive in Phase 3, so it needs a placeholder value.

I'd fix engine items 1–6 and 8 before Phase 1, since working around them in the game would be messier.

Can you change naga-engine itself, or should the game work around it?